const crypto = require('crypto');
const { EventEmitter } = require('events');
const fs = require('fs');
const path = require('path');
const tls = require('tls');
const core = require('./core');
const ownerKey = require('./owner-key');

/*
 * Online-Bereich im Launcher: Global Chat, wer ist da, und die Verwaltung für den Owner.
 * Spricht dieselbe Sprache wie client-mod/src/dev/kaname/strike/Online.java (MQTT 3.1.1, Inhalt AES-128-GCM).
 */
const NETWORK = require('../client/network.json');
const BROKERS = ['broker.hivemq.com', 'broker.emqx.io'];
const KEY = Buffer.from(NETWORK.key, 'base64url');
const ROOT = `kaname-strike/${crypto.createHash('sha256').update(KEY).digest('hex').slice(0, 20)}/`;
const OWNER_PUB = crypto.createPublicKey({ key: Buffer.from(NETWORK.owner, 'base64'), format: 'der', type: 'spki' });
const SESSION = crypto.randomBytes(8).toString('hex');
const file = (name) => path.join(core.dirs.game, name);
const FILES = { config: file('kaname-online.json'), rights: file('kaname-freigaben.json'), login: file('kaname-owner.json') };
const lower = (name) => name.toLowerCase();

const events = new EventEmitter();
const entries = new Map();
const speed = new Map();
const chat = [];
const seenIds = new Set();
let links = [];
let me = null;
let rights = { v: 0, p: {} };
let signed = null;
let owner = null;
let lastSaid = 0;
let vault = null;

function read(f) {
  try {
    return JSON.parse(fs.readFileSync(f, 'utf8'));
  } catch {
    return null;
  }
}

let pending = null;
/** Meldet Änderungen gebündelt an die Oberfläche. */
function changed() {
  if (!pending) pending = setTimeout(() => {
    pending = null;
    events.emit('change');
  }, 80);
}

/* ---------- Verschlüsselung und Unterschrift ---------- */
function encrypt(text) {
  const iv = crypto.randomBytes(12);
  const c = crypto.createCipheriv('aes-128-gcm', KEY, iv);
  return Buffer.concat([iv, c.update(text, 'utf8'), c.final(), c.getAuthTag()]);
}

function decrypt(data) {
  const d = crypto.createDecipheriv('aes-128-gcm', KEY, data.subarray(0, 12));
  d.setAuthTag(data.subarray(-16));
  return Buffer.concat([d.update(data.subarray(12, -16)), d.final()]).toString('utf8');
}

const sign = (text) => crypto.sign('sha256', Buffer.from(text), owner.key).toString('base64');
function verify(text, signature) {
  try {
    return crypto.verify('sha256', Buffer.from(text), OWNER_PUB, Buffer.from(signature, 'base64'));
  } catch {
    return false;
  }
}

/* ---------- Ränge und Freischaltungen ---------- */
const entry = (name) => (Object.hasOwn(rights.p, lower(name)) ? rights.p[lower(name)] : null);
function rank(name) {
  const e = entry(name);
  return e && (e.r === 'owner' || e.r === 'premium') ? e.r : 'player';
}
const ownerName = () => (Object.values(rights.p).find((e) => e.r === 'owner') || { n: NETWORK.name }).n;
/** Wer den Namen vom Owner benutzt, muss auch mit seinem Schlüssel unterschrieben haben. */
const genuine = (name, text, signature) => rank(name) !== 'owner' || (!!signature && verify(text, signature));

function accept(s, save) {
  if (!s || typeof s.d !== 'string' || typeof s.s !== 'string' || !verify(s.d, s.s)) return false;
  const next = JSON.parse(s.d);
  if (!next || !next.p || !(next.v > rights.v)) return false;
  rights = next;
  signed = s;
  if (save) core.writeJson(FILES.rights, s);
  changed();
  return true;
}

let linked = 0;
let rightsSeen = false;
let importPending = false;
/**
 * Erst schreiben, wenn die aktuelle Liste aus dem Netz da ist. Sonst könnte eine leere oder alte Liste
 * auf einem neuen PC alle Freischaltungen überschreiben. Kommt nach 8 Sekunden keine, gibt es noch keine.
 */
const settled = () => rightsSeen || (linked > 0 && Date.now() - linked > 8000);

function sync() {
  if (!owner || !settled()) return;
  claimName();
  if (importPending) {
    importPending = false;
    importOld();
  }
}

function rewrite(change) {
  if (!owner) throw new Error('Melde dich zuerst als Owner an.');
  if (!settled()) throw new Error('Noch keine Verbindung. Versuch es gleich nochmal.');
  const next = { v: Math.max(Date.now(), rights.v + 1), p: structuredClone(rights.p) };
  change(next.p);
  const d = JSON.stringify(next);
  const s = { d, s: sign(d) };
  accept(s, true);
  send('d', JSON.stringify(s), true);
}

const validName = (name) => /^\w{3,16}$/.test(name);
function edit({ name, rank: r, cosmetic, on, mute, remove }) {
  if (!validName(String(name))) throw new Error('Der Name braucht 3 bis 16 Zeichen: Buchstaben, Zahlen oder _.');
  if (rank(name) === 'owner') throw new Error('Der Owner-Rang kann nicht geändert werden.');
  rewrite((p) => {
    const k = lower(name);
    if (remove) {
      delete p[k];
      return;
    }
    const e = p[k] || { n: name, c: [], m: false };
    if (r) e.r = r === 'premium' ? 'premium' : undefined;
    if (cosmetic) e.c = on ? [...new Set([...(e.c || []), String(cosmetic)])].sort() : (e.c || []).filter((x) => x !== cosmetic);
    if (typeof mute === 'boolean') e.m = mute;
    p[k] = e;
  });
}

/** Trägt den eigenen Spielernamen als Owner ein, sobald er bekannt ist. */
function claimName() {
  if (!owner || !me || rank(me.n) === 'owner') return;
  rewrite((p) => {
    const k = lower(me.n);
    p[k] = { n: me.n, c: [], m: false, r: 'owner' };
  });
}

/* ---------- Owner-Anmeldung ---------- */
const derive = (password, salt) => crypto.scryptSync(password.normalize('NFC'), salt, 32, { N: 32768, r: 8, p: 1, maxmem: 64 * 1024 * 1024 });

function useCode(code) {
  const k = ownerKey.scalar(code);
  if (!k) throw new Error('Der Owner-Code ist nicht vollständig.');
  if (k.pub !== NETWORK.owner) throw new Error('Dieser Owner-Code ist falsch.');
  return k;
}

/** Erstes Einrichten: Code prüfen, danach schützt das eigene Passwort den Code auf diesem PC. */
function register({ code, user, password, keep }) {
  const k = useCode(code);
  if (!/^[\w .-]{3,24}$/.test(String(user))) throw new Error('Der Benutzername braucht 3 bis 24 Zeichen.');
  if (String(password).length < 8) throw new Error('Das Passwort braucht mindestens 8 Zeichen.');
  const salt = crypto.randomBytes(16);
  const iv = crypto.randomBytes(12);
  const c = crypto.createCipheriv('aes-256-gcm', derive(password, salt), iv);
  const data = Buffer.concat([c.update(String(code), 'utf8'), c.final(), c.getAuthTag()]);
  core.writeJson(FILES.login, { user, salt: salt.toString('base64'), iv: iv.toString('base64'), data: data.toString('base64') });
  finishLogin(k, String(code), keep);
  importPending = true;
  sync();
}

let failures = 0;
let lockedUntil = 0;
function login({ user, password, keep }) {
  const l = read(FILES.login);
  if (!l) throw new Error('Auf diesem PC ist noch kein Owner eingerichtet.');
  if (Date.now() < lockedUntil) throw new Error('Zu viele Versuche. Warte eine halbe Minute.');
  let code;
  try {
    const data = Buffer.from(l.data, 'base64');
    const d = crypto.createDecipheriv('aes-256-gcm', derive(String(password), Buffer.from(l.salt, 'base64')), Buffer.from(l.iv, 'base64'));
    d.setAuthTag(data.subarray(-16));
    code = Buffer.concat([d.update(data.subarray(0, -16)), d.final()]).toString('utf8');
    if (lower(String(user)) !== lower(l.user)) throw new Error('Name');
  } catch {
    if (++failures >= 5) {
      failures = 0;
      lockedUntil = Date.now() + 30000;
    }
    throw new Error('Benutzername oder Passwort ist falsch.');
  }
  failures = 0;
  finishLogin(useCode(code), code, keep);
}

function finishLogin(k, code, keep) {
  owner = k;
  const l = read(FILES.login);
  // "Angemeldet bleiben" nutzt den Windows-Tresor, der an das Windows-Konto gebunden ist.
  if (keep && vault) l.keep = vault.encrypt(code);
  else delete l.keep;
  core.writeJson(FILES.login, l);
  sync();
  publishMe();
  changed();
}

function logout() {
  owner = null;
  const l = read(FILES.login);
  if (l) {
    delete l.keep;
    core.writeJson(FILES.login, l);
  }
  changed();
}

/** Ränge aus Version 5 und 6 übernehmen. Alles über "Freund" wird Premium. */
function importOld() {
  const found = [];
  const v6 = read(file('kaname-rechte.json'));
  const v5 = read(file('kaname-raenge.json'));
  try {
    if (v6) for (const e of Object.values(JSON.parse(v6.d).p)) found.push({ n: e.n, premium: (e.c || []).includes('*') || ['admin', 'mod', 'legend', 'vip'].includes(e.r), c: (e.c || []).filter((x) => x !== '*'), m: !!e.m, owner: e.r === 'owner' });
    else if (v5) for (const [r, n] of Object.values(JSON.parse(v5.d).r)) found.push({ n, premium: ['admin', 'mod', 'legend', 'vip'].includes(r), c: [], m: false, owner: r === 'owner' });
  } catch (e) {
    core.log('Alte Ränge: ' + e.message);
  }
  const fresh = found.filter((e) => !e.owner && validName(e.n) && !entry(e.n));
  if (fresh.length) rewrite((p) => fresh.forEach((e) => (p[lower(e.n)] = { n: e.n, r: e.premium ? 'premium' : undefined, c: e.c, m: e.m })));
}

/* ---------- Wer ist da ---------- */
function online() {
  const best = new Map();
  for (const m of entries.values()) {
    if (Date.now() - m.seen > 100000) continue;
    const old = best.get(lower(m.n));
    if (!old || (old.s === 'launcher' && m.s !== 'launcher')) best.set(lower(m.n), m);
  }
  if (me && visible() && !best.has(lower(me.n))) best.set(lower(me.n), { ...me, s: 'launcher' });
  return [...best.values()].map((m) => ({ name: m.n, status: m.s, rank: rank(m.n), me: !!me && lower(me.n) === lower(m.n) }))
    .sort((a, b) => ['owner', 'premium', 'player'].indexOf(a.rank) - ['owner', 'premium', 'player'].indexOf(b.rank) || a.name.localeCompare(b.name));
}

const visible = () => (read(FILES.config) || {}).visible !== false;
function setVisible(on) {
  core.writeJson(FILES.config, { visible: on });
  if (on) publishMe();
  else send('p/' + SESSION, null, true);
  changed();
}

/** account: { name, uuid } oder null, wenn niemand angemeldet ist. */
function identify(account) {
  if (!account) {
    if (me) send('p/' + SESSION, null, true);
    me = null;
  } else if (!me || me.n !== account.name) {
    const u = (account.uuid || '').replace(/-/g, '').padEnd(32, '0').replace(/^(.{8})(.{4})(.{4})(.{4})(.{12}).*$/, '$1-$2-$3-$4-$5');
    me = { u, n: account.name, c: '', w: '', e: '', x: '', s: 'launcher' };
    sync();
    publishMe();
  }
  changed();
}

function myJson() {
  const m = { ...me, t: Date.now() };
  if (owner) m.g = sign(`${m.u}|${m.n}|${m.t}`);
  return JSON.stringify(m);
}

function publishMe() {
  if (me && visible()) send('p/' + SESSION, myJson(), true);
}

/* ---------- Chat ---------- */
function say(text) {
  text = String(text).replace(/\s+/g, ' ').trim().slice(0, 200);
  if (!text) return;
  if (!me) throw new Error('Melde dich zuerst mit deinem Spielkonto an.');
  if (!links.some((l) => l.ready)) throw new Error('Noch keine Verbindung. Versuch es gleich nochmal.');
  const e = entry(me.n);
  if (e && e.m) throw new Error('Der Owner hat dich im Chat stumm geschaltet.');
  if (rank(me.n) === 'owner' && !owner) throw new Error('Melde dich zuerst als Owner an, sonst glaubt dir niemand den Namen.');
  if (Date.now() - lastSaid < 1200) throw new Error('Nicht so schnell.');
  lastSaid = Date.now();
  const m = { i: crypto.randomBytes(8).toString('hex'), u: me.u, n: me.n, t: text, d: Date.now() };
  if (owner) m.g = sign(`${m.i}|${m.n}|${m.t}`);
  add(m, true);
  send('m', JSON.stringify(m), false);
}

function add(m, own) {
  if (seenIds.has(m.i)) return;
  seenIds.add(m.i);
  chat.push({ id: m.i, name: m.n, text: m.t, time: Date.now(), rank: rank(m.n), own });
  if (chat.length > 200) seenIds.delete(chat.shift().id);
  changed();
}

function flood(name) {
  const now = Date.now();
  let s = speed.get(name);
  if (!s || now - s.at > 10000) speed.set(name, (s = { at: now, n: 0 }));
  return ++s.n > 16;
}

/* ---------- Verbindung ---------- */
function receive(topic, data) {
  try {
    if (topic.startsWith('p/')) {
      if (!data.length) {
        if (entries.delete(topic)) changed();
        return;
      }
      const m = JSON.parse(decrypt(data));
      const old = entries.get(topic);
      if (!/^\w{1,16}$/.test(m.n) || !/^[0-9a-f-]{36}$/.test(m.u) || (entries.size > 1000 && !old) || !genuine(m.n, `${m.u}|${m.n}|${m.t}`, m.g) || (old && m.t < old.t)) return;
      entries.set(topic, { n: m.n, u: m.u, s: ['server', 'solo', 'menu', 'launcher'].includes(m.s) ? m.s : 'menu', t: m.t, seen: Date.now() });
      if (!old || old.n !== m.n || old.s !== m.s) changed();
    } else if (topic === 'm' && data.length) {
      const m = JSON.parse(decrypt(data));
      if (typeof m.i !== 'string' || m.i.length > 20 || typeof m.t !== 'string' || !m.t || m.t.length > 200 || !/^\w{1,16}$/.test(m.n)) return;
      const e = entry(m.n);
      if ((e && e.m) || !genuine(m.n, `${m.i}|${m.n}|${m.t}`, m.g) || flood(lower(m.n))) return;
      add(m, false);
    } else if (topic === 'd' && data.length) {
      const s = JSON.parse(decrypt(data));
      if (!verify(s.d, s.s)) return;
      accept(s, true);
      rightsSeen = true;
      sync();
    }
  } catch { /* Fremde oder kaputte Nachricht vom öffentlichen Vermittler */ }
}

const str = (s) => Buffer.concat([Buffer.from([s.length >> 8, s.length & 255]), Buffer.from(s)]);
function packet(type, body) {
  const head = [type];
  let n = body.length;
  do {
    head.push(n > 127 ? (n & 127) | 128 : n);
    n >>= 7;
  } while (n > 0);
  return Buffer.concat([Buffer.from(head), body]);
}

class Link {
  constructor(host) {
    this.host = host;
    this.wait = 5;
    this.open();
  }

  open() {
    this.ready = false;
    let buffer = Buffer.alloc(0);
    const s = (this.socket = tls.connect({ host: this.host, port: 8883, servername: this.host }));
    s.setTimeout(70000, () => s.destroy());
    s.on('secureConnect', () => s.write(packet(0x10, Buffer.concat([str('MQTT'), Buffer.from([4, 0x02 | 0x04 | 0x20, 0, 40]), str('ksl' + SESSION), str(ROOT + 'p/' + SESSION), Buffer.from([0, 0])]))));
    s.on('data', (d) => {
      buffer = Buffer.concat([buffer, d]);
      for (;;) {
        let length = 0;
        let at = 1;
        let done = false;
        for (let shift = 0; at < buffer.length && shift < 28; shift += 7) {
          const x = buffer[at++];
          length |= (x & 127) << shift;
          if (x < 128) {
            done = true;
            break;
          }
        }
        if (!done || buffer.length < at + length) return;
        if (length > 200000) return s.destroy();
        this.packet(buffer[0], buffer.subarray(at, at + length));
        buffer = buffer.subarray(at + length);
      }
    });
    s.on('error', () => {});
    s.on('close', () => {
      clearInterval(this.timer);
      if (this.ready) this.wait = 5;
      this.ready = false;
      changed();
      if (this.stopped) return;
      this.retry = setTimeout(() => this.open(), this.wait * 1000);
      this.wait = Math.min(120, this.wait * 2);
    });
  }

  packet(type, body) {
    if (type >> 4 === 2) {
      if (body[1] !== 0) return this.socket.destroy();
      const topics = ['p/+', 'd', 'm'].map((t) => Buffer.concat([str(ROOT + t), Buffer.from([0])]));
      this.socket.write(packet(0x82, Buffer.concat([Buffer.from([0, 1]), ...topics])));
      this.ready = true;
      if (!linked) {
        linked = Date.now();
        setTimeout(sync, 8200);
      }
      publishMe();
      let ticks = 0;
      this.timer = setInterval(() => {
        this.socket.write(packet(0xc0, Buffer.alloc(0)));
        publishMe();
        // Hat der Vermittler die Freischaltungen verloren, geben wir sie wieder weiter.
        if (ticks++ % 20 === 0 && signed && !this.sawRights) this.publish('d', JSON.stringify(signed), true);
      }, 30000);
      changed();
    } else if (type >> 4 === 3) {
      const n = body.readUInt16BE(0);
      const topic = body.subarray(2, 2 + n).toString();
      if (!topic.startsWith(ROOT)) return;
      const data = body.subarray(2 + n + (type & 6 ? 2 : 0));
      const t = topic.slice(ROOT.length);
      receive(t, data);
      if (t === 'd') this.sawRights = true;
    }
  }

  publish(topic, json, keep) {
    if (this.ready) this.socket.write(packet(keep ? 0x31 : 0x30, Buffer.concat([str(ROOT + topic), json === null ? Buffer.alloc(0) : encrypt(json)])));
  }

  close() {
    this.stopped = true;
    clearTimeout(this.retry);
    if (this.ready) {
      this.publish('p/' + SESSION, null, true);
      this.socket.end(packet(0xe0, Buffer.alloc(0)));
    } else this.socket.destroy();
  }
}

function send(topic, json, keep) {
  for (const l of links) l.publish(topic, json, keep);
}

function start(options = {}) {
  vault = options.vault || null;
  accept(read(FILES.rights), false);
  const l = read(FILES.login);
  if (l && l.keep && vault) {
    try {
      owner = useCode(vault.decrypt(l.keep));
    } catch {
      core.log('Gespeicherte Owner-Anmeldung ist nicht mehr gültig');
    }
  }
  links = BROKERS.map((b) => new Link(b));
}

function stop() {
  for (const l of links) l.close();
  links = [];
}

function state() {
  const l = read(FILES.login);
  const list = Object.values(rights.p).map((e) => ({ name: e.n, rank: rank(e.n), cosmetics: e.c || [], muted: !!e.m }));
  return {
    connected: links.filter((x) => x.ready).length, visible: visible(), name: me ? me.n : null, rank: me ? rank(me.n) : null, ownerName: ownerName(),
    online: online(), chat: chat.slice(-120), owner: { registered: !!l, user: l ? l.user : '', loggedIn: !!owner, list: owner ? list : [] }
  };
}

/** Schlüssel für das Spiel, nur wenn der Owner angemeldet ist. */
const secret = () => (owner ? owner.priv : null);

module.exports = { events, start, stop, state, identify, say, edit, register, login, logout, setVisible, secret };
