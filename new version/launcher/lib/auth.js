const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const core = require('./core');

/*
 * Anmeldung über die Microsoft-Seite. Das Passwort sieht nur Microsoft, nie dieser Launcher.
 * CLIENT_ID ist die öffentliche Kennung vom Minecraft Launcher. Für eine öffentliche Version von
 * Kaname Strike sollte hier eine eigene, von Mojang freigeschaltete Kennung stehen.
 */
const CLIENT_ID = '00000000402b5328';
const REDIRECT = 'https://login.live.com/oauth20_desktop.srf';
const SCOPE = 'XboxLive.signin offline_access';
const AUTHORIZE = 'https://login.live.com/oauth20_authorize.srf?' + new URLSearchParams({
  client_id: CLIENT_ID, response_type: 'code', redirect_uri: REDIRECT, scope: SCOPE, prompt: 'select_account'
});
const file = path.join(core.dirs.game, 'kaname-konto.json');
const XBOX_ERRORS = {
  2148916233: 'Dieses Microsoft-Konto hat noch kein Xbox-Profil. Melde dich einmal auf minecraft.net an und versuche es dann nochmal.',
  2148916235: 'Xbox Live ist in deinem Land nicht verfügbar.',
  2148916236: 'Für dieses Konto fehlt eine Altersbestätigung bei Xbox.',
  2148916237: 'Für dieses Konto fehlt eine Altersbestätigung bei Xbox.',
  2148916238: 'Das ist ein Kinderkonto. Ein Erwachsener muss es zuerst zu einer Microsoft-Familie hinzufügen.'
};

/** Verschlüsselung kommt aus main.js (Windows-Datenschutz über Electron safeStorage). */
let vault = null;
const useVault = (v) => (vault = v);

function read() {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch {
    return {};
  }
}
const write = (data) => core.writeJson(file, data);

async function request(url, options, step) {
  let res;
  try {
    res = await fetch(url, { ...options, signal: AbortSignal.timeout(20000) });
  } catch {
    throw Object.assign(new Error('Keine Verbindung zum Anmelde-Server. Prüfe dein Internet.'), { network: true });
  }
  const body = await res.json().catch(() => ({}));
  if (!res.ok) throw Object.assign(new Error(`${step} fehlgeschlagen (Fehler ${res.status}).`), { status: res.status, body });
  return body;
}
const json = (body, headers = {}) => ({ method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'application/json', ...headers }, body: JSON.stringify(body) });
const token = (values) => request('https://login.live.com/oauth20_token.srf', {
  method: 'POST', body: new URLSearchParams({ client_id: CLIENT_ID, redirect_uri: REDIRECT, scope: SCOPE, ...values })
}, 'Microsoft-Anmeldung');

/** Microsoft-Token -> Xbox -> Minecraft -> Spielerprofil. */
async function finish(ms) {
  const xbl = await request('https://user.auth.xboxlive.com/user/authenticate', json({
    Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: 'd=' + ms.access_token },
    RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT'
  }), 'Xbox-Anmeldung');
  let xsts;
  try {
    xsts = await request('https://xsts.auth.xboxlive.com/xsts/authorize', json({
      Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.Token] }, RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT'
    }), 'Xbox-Freigabe');
  } catch (e) {
    throw XBOX_ERRORS[e.body && e.body.XErr] ? new Error(XBOX_ERRORS[e.body.XErr]) : e;
  }
  const mc = await request('https://api.minecraftservices.com/authentication/login_with_xbox', json({
    identityToken: `XBL3.0 x=${xsts.DisplayClaims.xui[0].uhs};${xsts.Token}`
  }), 'Minecraft-Anmeldung');
  let profile;
  try {
    profile = await request('https://api.minecraftservices.com/minecraft/profile', { headers: { Authorization: 'Bearer ' + mc.access_token } }, 'Minecraft-Profil');
  } catch (e) {
    if (e.status === 404) throw new Error('Auf diesem Konto wurde keine Minecraft: Java Edition gefunden.');
    throw e;
  }
  const secret = JSON.stringify({ access: mc.access_token, refresh: ms.refresh_token });
  write({
    ...read(), mode: 'microsoft', owned: true,
    microsoft: { name: profile.name, uuid: profile.id, expires: Date.now() + mc.expires_in * 1000, secret: vault.encrypt(secret) }
  });
  core.log('Angemeldet als ' + profile.name);
}

/** openWindow zeigt die Microsoft-Seite und liefert die Adresse, auf die sie am Ende weiterleitet. */
async function login(openWindow) {
  const url = await openWindow(AUTHORIZE, REDIRECT);
  if (!url) return false;
  const query = new URL(url).searchParams;
  if (query.get('error') === 'access_denied') return false;
  if (!query.get('code')) throw new Error('Microsoft hat die Anmeldung abgebrochen.');
  await finish(await token({ grant_type: 'authorization_code', code: query.get('code') }));
  return true;
}

function logout() {
  const { microsoft, ...rest } = read();
  write({ ...rest, mode: rest.offlineName ? 'offline' : undefined });
}

/** Offline spielen geht, sobald auf diesem PC einmal ein Konto mit Minecraft: Java Edition angemeldet war. */
function owned() {
  if (read().owned) return true;
  return ['launcher_accounts.json', 'launcher_accounts_microsoft_store.json'].some((name) => {
    try {
      const { accounts } = JSON.parse(fs.readFileSync(path.join(core.dirs.official, name), 'utf8'));
      return Object.values(accounts).some((a) => a.minecraftProfile && a.minecraftProfile.id && a.minecraftProfile.name);
    } catch {
      return false;
    }
  });
}

/** Gleiche Spieler-ID, die auch Minecraft-Server im Offline-Modus vergeben. */
function offlineUuid(name) {
  const h = crypto.createHash('md5').update('OfflinePlayer:' + name).digest();
  h[6] = (h[6] & 0x0f) | 0x30;
  h[8] = (h[8] & 0x3f) | 0x80;
  return h.toString('hex');
}

function useOffline(name) {
  if (!owned()) throw new Error('Melde dich bitte einmal mit Microsoft an. Danach geht der Offline-Modus auch ohne Internet.');
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) throw new Error('Der Name braucht 3 bis 16 Zeichen: Buchstaben, Zahlen oder _.');
  write({ ...read(), mode: 'offline', offlineName: name });
}

function useMicrosoft() {
  if (!read().microsoft) throw new Error('Du bist noch nicht mit Microsoft angemeldet.');
  write({ ...read(), mode: 'microsoft' });
}

/** Konto für den Spielstart. Abgelaufene Anmeldungen werden vorher erneuert. */
async function current() {
  const data = read();
  if (data.mode === 'offline' && owned()) return { name: data.offlineName, uuid: offlineUuid(data.offlineName) };
  if (data.mode !== 'microsoft' || !data.microsoft) throw new Error('Melde dich zuerst an.');
  const open = () => {
    try {
      return JSON.parse(vault.decrypt(read().microsoft.secret));
    } catch {
      throw new Error('Die gespeicherte Anmeldung ist nicht lesbar. Melde dich bitte neu an.');
    }
  };
  if (data.microsoft.expires < Date.now() + 10 * 60000) {
    try {
      await finish(await token({ grant_type: 'refresh_token', refresh_token: open().refresh }));
    } catch (e) {
      if (e.network) throw new Error('Keine Internetverbindung. Du kannst unter „Konto“ in den Offline-Modus wechseln.');
      if (e.status === 400) throw new Error('Deine Anmeldung ist abgelaufen. Melde dich bitte neu an.');
      throw e;
    }
  }
  const { name, uuid } = read().microsoft;
  return { name, uuid, token: open().access };
}

function publicState() {
  const d = read();
  return { uuid: d.mode === 'offline' ? offlineUuid(d.offlineName) : d.microsoft && d.microsoft.uuid, mode: d.mode || null, name: d.mode === 'offline' ? d.offlineName : d.microsoft && d.microsoft.name, microsoft: d.microsoft ? d.microsoft.name : null, offlineName: d.offlineName || '', owned: owned() };
}

/** Skin-Datei als data-URL, damit die Oberfläche den Kopf zeichnen kann. */
let skin = { uuid: null, url: null };
async function skinUrl() {
  const d = read();
  if (d.mode !== 'microsoft' || !d.microsoft) return null;
  if (skin.uuid === d.microsoft.uuid) return skin.url;
  try {
    const p = await request('https://sessionserver.mojang.com/session/minecraft/profile/' + d.microsoft.uuid, {}, 'Skin');
    const t = JSON.parse(Buffer.from(p.properties.find((x) => x.name === 'textures').value, 'base64').toString()).textures;
    const res = await fetch(t.SKIN.url.replace('http://', 'https://'));
    skin = { uuid: d.microsoft.uuid, url: 'data:image/png;base64,' + Buffer.from(await res.arrayBuffer()).toString('base64') };
    return skin.url;
  } catch {
    return null;
  }
}

module.exports = { useVault, login, logout, useOffline, useMicrosoft, current, publicState, skinUrl, offlineUuid };
