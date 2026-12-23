const fs = require('fs');
const os = require('os');
const path = require('path');
const crypto = require('crypto');
const { spawn, execFile } = require('child_process');

const WIN = process.platform === 'win32';
const OS = WIN ? 'windows' : 'linux';
const VANILLA = {
  url: 'https://piston-meta.mojang.com/v1/packages/d546f1707a3f2b7d034eece5ea2e311eda875787/1.8.9.json',
  sha1: 'd546f1707a3f2b7d034eece5ea2e311eda875787'
};
const JAVA_URL = `https://api.adoptium.net/v3/binary/latest/8/ga/${WIN ? 'windows' : 'linux'}/x64/jre/hotspot/normal/eclipse`;
const FORGE = require('../forge-version.json');
const MODS = require('../mods.json');
const CLIENT_JAR = 'kaname-client.jar';
// Motion Blur ist jetzt eingebaut. Zwei davon gleichzeitig würden sich stören.
const RETIRED = ['PolyBlur-1.8.9-forge-1.0.2.jar'];
const THEMES = ['moon', 'sakura', 'storm'];

const appData = process.env.APPDATA || path.join(os.homedir(), '.config');
const localData = process.env.LOCALAPPDATA || path.join(os.homedir(), '.local');
const dirs = {
  official: path.join(appData, '.minecraft'),
  game: path.join(appData, '.kaname-strike'),
  data: path.join(localData, 'KanameStrike', 'minecraft'),
  java: path.join(localData, 'KanameStrike', 'java8')
};
dirs.mods = path.join(dirs.game, 'mods');
dirs.libraries = path.join(dirs.data, 'libraries');
dirs.assets = path.join(dirs.data, 'assets');
dirs.natives = path.join(dirs.data, 'natives');
const clientJar = path.join(dirs.data, '1.8.9.jar');
const versionFile = path.join(dirs.data, '1.8.9.json');
const logConfig = path.join(dirs.data, 'log4j-1.7.xml');
const doneFile = path.join(dirs.data, 'fertig.json');
const configFile = path.join(dirs.game, 'kaname.json');
const themeFile = path.join(dirs.game, 'config', 'kaname-strike.properties');
const logFile = path.join(dirs.game, 'kaname-launcher.log');
const gameLog = path.join(dirs.game, 'kaname-spiel.log');

function log(message) {
  const line = `[${new Date().toISOString()}] ${message}`;
  try {
    fs.mkdirSync(dirs.game, { recursive: true });
    fs.appendFileSync(logFile, line + '\n');
  } catch { /* Log darf nie den Launcher stoppen */ }
}

/* ---------- Dateien ---------- */
function writeJson(file, data) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  const tmp = file + '.tmp';
  fs.writeFileSync(tmp, JSON.stringify(data, null, 2));
  fs.renameSync(tmp, file);
}

function sha1(file) {
  return new Promise((resolve, reject) => {
    const hash = crypto.createHash('sha1');
    fs.createReadStream(file).on('data', (d) => hash.update(d)).on('end', () => resolve(hash.digest('hex'))).on('error', reject);
  });
}

async function download(url, dest, expected, onBytes) {
  if (expected && fs.existsSync(dest) && (await sha1(dest)) === expected) return;
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  const part = dest + '.part';
  let last;
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      const res = await fetch(url, { headers: { 'User-Agent': 'KanameStrike/3.0' } });
      if (!res.ok) throw new Error('HTTP ' + res.status);
      const total = Number(res.headers.get('content-length') || 0);
      const out = await fs.promises.open(part, 'w');
      let got = 0;
      try {
        for await (const chunk of res.body) {
          await out.writeFile(chunk);
          got += chunk.length;
          if (onBytes) onBytes(got, total);
        }
      } finally {
        await out.close();
      }
      if (total && got < total && !res.headers.get('content-encoding')) throw new Error('Download abgebrochen');
      if (expected && (await sha1(part)) !== expected) throw new Error('Prüfsumme falsch');
      fs.rmSync(dest, { force: true });
      fs.renameSync(part, dest);
      return;
    } catch (e) {
      last = e;
      log(`Versuch ${attempt} fehlgeschlagen: ${url}: ${e.message}`);
      await new Promise((r) => setTimeout(r, attempt * 1000));
    }
  }
  fs.rmSync(part, { force: true });
  throw new Error(`${path.basename(dest)} konnte nicht geladen werden (${last.message}).`);
}

/* ---------- Einstellungen ---------- */
function defaultRam() {
  return os.totalmem() / 1024 ** 3 < 7 ? 2 : 3;
}

function config() {
  const base = { ram: defaultRam(), profile: 'smooth', mods: MODS.filter((m) => m.default).map((m) => m.id) };
  try {
    return { ...base, ...JSON.parse(fs.readFileSync(configFile, 'utf8')), fullbright: fullbright() };
  } catch {
    return { ...base, fullbright: fullbright() };
  }
}

function saveConfig(patch) {
  const next = { ...config() };
  if (Number.isInteger(patch.ram)) next.ram = Math.min(8, Math.max(2, patch.ram));
  if (typeof patch.fullbright === 'boolean') {
    next.fullbright = patch.fullbright;
    writeProperties(themeFile, { ...readProperties(themeFile), fullbright: patch.fullbright });
  }
  if (Object.hasOwn(PROFILES, patch.profile)) Object.assign(next, { profile: patch.profile, applied: null });
  if (Array.isArray(patch.mods)) next.mods = MODS.map((m) => m.id).filter((id) => patch.mods.includes(id));
  writeJson(configFile, next);
  return next;
}

/* ---------- Java 8 ---------- */
function findJava(dir = dirs.java, depth = 0) {
  if (!fs.existsSync(dir) || depth > 3) return null;
  const direct = path.join(dir, 'bin', WIN ? 'javaw.exe' : 'java');
  if (fs.existsSync(direct)) return direct;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (!e.isDirectory()) continue;
    const hit = findJava(path.join(dir, e.name), depth + 1);
    if (hit) return hit;
  }
  return null;
}

function run(cmd, args) {
  return new Promise((resolve, reject) =>
    execFile(cmd, args, { windowsHide: true }, (err, out) => (err ? reject(err) : resolve(out)))
  );
}

async function installJava(onBytes) {
  if (findJava()) return;
  const archive = dirs.java + (WIN ? '.zip' : '.tar.gz');
  const tmp = dirs.java + '-neu';
  await download(JAVA_URL, archive, null, onBytes);
  fs.rmSync(tmp, { recursive: true, force: true });
  await extract(archive, tmp);
  if (!findJava(tmp)) throw new Error('Java 8 wurde nicht richtig entpackt.');
  fs.rmSync(dirs.java, { recursive: true, force: true });
  fs.renameSync(tmp, dirs.java);
  fs.rmSync(archive, { force: true });
}

/* ---------- Minecraft + Forge ---------- */
const readVersion = () => JSON.parse(fs.readFileSync(versionFile, 'utf8'));

function libraries(version) {
  const allowed = (lib) => {
    if (!lib.rules) return true;
    let ok = false;
    for (const r of lib.rules) if (!r.os || r.os.name === OS) ok = r.action === 'allow';
    return ok;
  };
  const list = version.libraries.filter(allowed);
  const jars = [...FORGE.libraries, ...list].map((l) => l.downloads.artifact).filter(Boolean);
  const natives = list
    .filter((l) => l.natives && l.natives[OS])
    .map((l) => l.downloads.classifiers[l.natives[OS].replace('${arch}', '64')])
    .filter(Boolean);
  return { jars, natives };
}

const libPath = (a) => path.join(dirs.libraries, ...a.path.split('/'));

/** Lädt mehrere Dateien gleichzeitig. Der erste Fehler bricht alles ab. */
async function parallel(items, workers, fn) {
  let next = 0;
  await Promise.all(Array.from({ length: Math.min(workers, items.length) }, async () => {
    while (next < items.length) await fn(items[next++]);
  }));
}

/** Dateien vom offiziellen Launcher mitbenutzen, wenn sie schon auf dem PC liegen. */
async function fetchShared(url, dest, sha, officialPath) {
  if (!fs.existsSync(dest)) {
    const source = path.join(dirs.official, ...officialPath);
    if (fs.existsSync(source) && (await sha1(source)) === sha) {
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.copyFileSync(source, dest);
      return;
    }
  }
  await download(url, dest, sha);
}

async function extract(archive, dest) {
  fs.mkdirSync(dest, { recursive: true });
  if (!WIN && !archive.endsWith('.gz')) return run('unzip', ['-qo', archive, '-d', dest]);
  // Absichtlich das Windows-eigene tar: ein tar aus Git kann keine ZIPs und versteht "C:" falsch.
  const tar = WIN ? path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'tar.exe') : 'tar';
  return run(tar, ['-xf', archive, '-C', dest]);
}

async function installGame(progress) {
  await download(VANILLA.url, versionFile, VANILLA.sha1);
  const version = readVersion();
  const client = version.downloads.client;
  progress('Minecraft 1.8.9', 0);
  await fetchShared(client.url, clientJar, client.sha1, ['versions', '1.8.9', '1.8.9.jar']);
  // Diese Datei schließt die Log4j-Sicherheitslücke von 1.8.9.
  await download(version.logging.client.file.url, logConfig, version.logging.client.file.sha1);

  const { jars, natives } = libraries(version);
  let n = 0;
  const files = [...jars, ...natives];
  await parallel(files, 6, async (a) => {
    await fetchShared(a.url, libPath(a), a.sha1, ['libraries', ...a.path.split('/')]);
    progress(`Bibliotheken ${++n} von ${files.length}`, (n / files.length) * 0.4);
  });
  fs.rmSync(dirs.natives, { recursive: true, force: true });
  for (const a of natives) await extract(libPath(a), dirs.natives);

  const index = path.join(dirs.assets, 'indexes', version.assetIndex.id + '.json');
  await download(version.assetIndex.url, index, version.assetIndex.sha1);
  const hashes = [...new Set(Object.values(JSON.parse(fs.readFileSync(index, 'utf8')).objects).map((o) => o.hash))];
  n = 0;
  await parallel(hashes, 16, async (h) => {
    const rel = ['objects', h.slice(0, 2), h];
    await fetchShared(`https://resources.download.minecraft.net/${h.slice(0, 2)}/${h}`, path.join(dirs.assets, ...rel), h, ['assets', ...rel]);
    if (++n % 10 === 0 || n === hashes.length) progress(`Sounds und Sprachen ${n} von ${hashes.length}`, 0.4 + (n / hashes.length) * 0.6);
  });
  writeJson(doneFile, { forge: FORGE.id, version: 4 });
}

function gameInstalled() {
  if (![doneFile, clientJar, versionFile, logConfig].every((f) => fs.existsSync(f))) return false;
  return libraries(readVersion()).jars.every((a) => fs.existsSync(libPath(a)));
}

/* ---------- Mods ---------- */
async function syncMods(onFile = () => {}) {
  const wanted = MODS.filter((m) => config().mods.includes(m.id));
  fs.mkdirSync(dirs.mods, { recursive: true });
  // Nur Dateien anfassen, die der Launcher selbst verwaltet. Eigene Mods bleiben liegen.
  for (const m of MODS) if (!wanted.includes(m)) fs.rmSync(path.join(dirs.mods, m.file), { force: true });
  for (const old of RETIRED) fs.rmSync(path.join(dirs.mods, old), { force: true });
  // Die Mod liegt als Text (Base64) bei, weil .jar-Dateien beim Speichern des Projekts verloren gehen können.
  const own = Buffer.from(fs.readFileSync(path.join(__dirname, '..', 'client', 'kaname-client.txt'), 'utf8'), 'base64');
  const ownTarget = path.join(dirs.mods, CLIENT_JAR);
  if (!fs.existsSync(ownTarget) || !own.equals(fs.readFileSync(ownTarget))) fs.writeFileSync(ownTarget, own);
  let n = 0;
  for (const m of wanted) {
    onFile(++n, wanted.length, m.name);
    await download(m.url, path.join(dirs.mods, m.file), m.sha1);
  }
}

const isOptifine = (f) => /^(preview_)?OptiFine_1\.8\.9_.*\.jar$/i.test(f);

function customMods() {
  if (!fs.existsSync(dirs.mods)) return [];
  return fs.readdirSync(dirs.mods).filter((f) => f.toLowerCase().endsWith('.jar') && f !== CLIENT_JAR && !MODS.some((m) => m.file === f));
}

function addMod(file) {
  const name = path.basename(file);
  if (!name.toLowerCase().endsWith('.jar')) throw new Error('Das ist keine .jar-Datei.');
  fs.mkdirSync(dirs.mods, { recursive: true });
  if (isOptifine(name)) for (const f of customMods().filter(isOptifine)) fs.rmSync(path.join(dirs.mods, f));
  fs.copyFileSync(file, path.join(dirs.mods, name));
}

function removeMod(name) {
  if (customMods().includes(name)) fs.rmSync(path.join(dirs.mods, name));
}

/** Holt eine fertig geladene OptiFine-Datei aus dem Downloads-Ordner. */
function importOptifine(downloads) {
  if (customMods().some(isOptifine) || !downloads || !fs.existsSync(downloads)) return false;
  const hit = fs.readdirSync(downloads).filter(isOptifine).sort().pop();
  if (!hit) return false;
  addMod(path.join(downloads, hit));
  return true;
}

/* ---------- Spiel-Einstellungen ---------- */
/*
 * FPS-Profile. mc landet in options.txt, of in optionsof.txt von OptiFine.
 * Sie werden nur beim Wechsel geschrieben, eigene Änderungen im Spiel bleiben also erhalten.
 */
const OPTIFINE_BASE = {
  ofFastMath: true, ofFastRender: true, ofLazyChunkLoading: true, ofChunkUpdates: 1, ofSmoothWorld: true, ofRenderRegions: true, ofShowCapes: true,
  ofAutoSaveTicks: 4000, ofDynamicLights: 3, ofFogType: 3, ofCustomSky: true, ofAaLevel: 0
};
const MAX_OF = {
  ...OPTIFINE_BASE, ofAoLevel: 0, ofTrees: 1, ofDroppedItems: 1, ofRain: 3, ofClouds: 3, ofBetterGrass: 3, ofConnectedTextures: 3, ofSmoothBiomes: false, ofSwampColors: false,
  ofAnimatedWater: 2, ofAnimatedLava: 2, ofAnimatedFire: false, ofAnimatedPortal: false, ofAnimatedRedstone: false, ofAnimatedExplosion: false, ofAnimatedSmoke: false,
  ofVoidParticles: false, ofWaterParticles: false, ofPortalParticles: false, ofRainSplash: false, ofDrippingWaterLava: false, ofStars: false, ofVignette: 1, ofAfLevel: 1
};
const PROFILES = {
  // boost sind Einstellungen der Kaname-Mod: wie weit Namensschilder und Cosmetics gezeichnet werden.
  schwach: {
    mc: { renderDistance: 4, maxFps: 260, enableVsync: false, fancyGraphics: false, ao: 0, particles: 2, renderClouds: false, useVbo: true, entityShadows: false, mipmapLevels: 0 },
    of: { ...MAX_OF, ofCustomSky: false, ofRandomMobs: false, ofCustomColors: false, ofNaturalTextures: false },
    boost: { 'boost.tags': 24, 'boost.cosmetics': 14, blur: false }, far: 40
  },
  max: {
    mc: { renderDistance: 6, maxFps: 260, enableVsync: false, fancyGraphics: false, ao: 0, particles: 2, renderClouds: false, useVbo: true, entityShadows: false, mipmapLevels: 0 },
    of: MAX_OF,
    boost: { 'boost.tags': 48, 'boost.cosmetics': 28 }
  },
  smooth: {
    mc: { renderDistance: 8, maxFps: 260, enableVsync: false, fancyGraphics: false, ao: 1, particles: 1, renderClouds: false, useVbo: true, entityShadows: false, mipmapLevels: 4 },
    of: { ...OPTIFINE_BASE, ofAoLevel: 0.5, ofTrees: 4, ofDroppedItems: 1, ofRain: 1, ofClouds: 3, ofSmoothBiomes: true, ofAnimatedWater: 0, ofAnimatedLava: 0, ofAnimatedFire: true, ofAnimatedPortal: true, ofVignette: 1, ofAfLevel: 1 }
  },
  schoen: {
    mc: { renderDistance: 12, maxFps: 260, enableVsync: false, fancyGraphics: true, ao: 2, particles: 0, renderClouds: true, useVbo: true, entityShadows: true, mipmapLevels: 4 },
    of: { ...OPTIFINE_BASE, ofFastRender: false, ofAoLevel: 1, ofTrees: 2, ofDroppedItems: 2, ofRain: 2, ofClouds: 2, ofSmoothBiomes: true, ofConnectedTextures: 2, ofAnimatedWater: 0, ofAnimatedLava: 0, ofAnimatedFire: true, ofAnimatedPortal: true, ofFogType: 1, ofVignette: 2, ofAfLevel: 1 }
  }
};

function setOptions(values, name = 'options.txt') {
  const file = path.join(dirs.game, name);
  const lines = fs.existsSync(file) ? fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean) : [];
  for (const [key, value] of Object.entries(values)) {
    const i = lines.findIndex((l) => l.startsWith(key + ':'));
    if (i >= 0) lines[i] = `${key}:${value}`;
    else lines.push(`${key}:${value}`);
  }
  fs.mkdirSync(dirs.game, { recursive: true });
  fs.writeFileSync(file, lines.join('\n') + '\n');
}

/**
 * Patcher und Entity Culling suchen beide nach verdeckten Spielern. Ohne OptiFine kostet das in vollen Lobbys rund ein Viertel der FPS,
 * deshalb macht es nur noch einer. Wird nur einmal pro Änderung geschrieben, damit eigene Einstellungen bleiben.
 */
function tunePatcher(c) {
  const wanted = `8:${c.mods.includes('entityculling')}:${PROFILES[c.profile].far || 0}`;
  if (c.tuned === wanted) return;
  const far = PROFILES[c.profile].far;
  const values = {
    entityCulling: !c.mods.includes('entityculling'), entityRenderDistanceToggle: !!far,
    ...(far && { entityRenderDistance: far, playerRenderDistance: far, passiveEntityRenderDistance: far, hostileEntityRenderDistance: far, tileEntityRenderDistance: far })
  };
  for (const dir of [['OneConfig', 'profiles', 'Default Profile'], ['OneConfig', 'config']]) {
    const file = path.join(dirs.game, ...dir, 'patcher.json');
    if (dir.length === 2 && !fs.existsSync(file)) continue;
    let data = {};
    try {
      if (fs.existsSync(file)) data = JSON.parse(fs.readFileSync(file, 'utf8'));
    } catch {
      log('Patcher-Einstellungen sind nicht lesbar und bleiben unverändert');
      return;
    }
    writeJson(file, { ...data, ...values });
  }
  writeJson(configFile, { ...config(), tuned: wanted });
}

function applyOptions() {
  const first = !fs.existsSync(path.join(dirs.game, 'options.txt'));
  let c = config();
  if (first || c.appliedLang !== lang()) {
    setOptions({ lang: lang() === 'en' ? 'en_US' : 'de_DE' });
    writeJson(configFile, (c = { ...c, appliedLang: lang() }));
  }
  if (first || c.applied !== c.profile) {
    setOptions(PROFILES[c.profile].mc);
    setOptions(PROFILES[c.profile].of, 'optionsof.txt');
    const boost = PROFILES[c.profile].boost || { 'boost.tags': 64, 'boost.cosmetics': 40 };
    writeProperties(themeFile, { ...readProperties(themeFile), ...boost });
    writeJson(configFile, (c = { ...c, applied: c.profile }));
  }
  tunePatcher(c);
  setOptions({ gamma: c.fullbright ? '100.0' : '1.0' });
}

/* ---------- Design (gemeinsam mit der Kaname-Mod) ---------- */
function readProperties(file) {
  const out = {};
  if (fs.existsSync(file)) {
    for (const line of fs.readFileSync(file, 'latin1').split(/\r?\n/)) {
      const at = line.indexOf('=');
      if (at > 0 && !line.startsWith('#')) out[line.slice(0, at).trim()] = line.slice(at + 1).trim();
    }
  }
  return out;
}

function writeProperties(file, values) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, Object.entries(values).map(([k, v]) => `${k}=${v}`).join('\n') + '\n');
}

/** Fullbright wird im Spiel und im Launcher geschaltet, gespeichert wird es an einer Stelle. */
function fullbright() {
  return readProperties(themeFile).fullbright !== 'false';
}

function theme() {
  const id = readProperties(themeFile).theme;
  return THEMES.includes(id) ? id : 'moon';
}

/** Sprache für Launcher und Spiel. Ohne Auswahl gilt die Sprache von Windows. */
let systemLang = 'en';
const useSystemLang = (code) => (systemLang = String(code).toLowerCase().startsWith('de') ? 'de' : 'en');
function lang() {
  const l = readProperties(themeFile).lang;
  return l === 'de' || l === 'en' ? l : systemLang;
}

function setLang(id) {
  if (id === 'de' || id === 'en') writeProperties(themeFile, { ...readProperties(themeFile), lang: id });
}

function setTheme(id) {
  if (THEMES.includes(id)) writeProperties(themeFile, { ...readProperties(themeFile), theme: id });
}

/** Den Ladebildschirm zeichnet die Kaname-Mod (core/Storm.java). Hier wird er nur eingeschaltet, mit Schwarz als Rückfall. */
function applySplash() {
  const file = path.join(dirs.game, 'config', 'splash.properties');
  const black = '0x000000';
  writeProperties(file, { ...readProperties(file), enabled: true, background: black, font: black, bar: black, barBorder: black, barBackground: black, logoTexture: 'textures/gui/title/mojang.png' });
}

/* ---------- Spiel starten ---------- */
let game = null;

function launchArgs(account) {
  const version = readVersion();
  const heap = process.env.KANAME_HEAP || `${config().ram}G`;
  const cp = [...libraries(version).jars.map(libPath), clientJar];
  const values = {
    auth_player_name: account.name, version_name: 'Kaname Strike', game_directory: dirs.game, assets_root: dirs.assets,
    assets_index_name: version.assetIndex.id, auth_uuid: account.uuid, auth_access_token: account.token || '0', user_properties: '{}',
    user_type: account.token ? 'msa' : 'legacy'
  };
  return [
    `-Xmx${heap}`, `-Xms${heap}`, '-XX:+UnlockExperimentalVMOptions', '-XX:+UseG1GC', '-XX:G1NewSizePercent=30', '-XX:G1MaxNewSizePercent=50', '-XX:G1ReservePercent=15',
    '-XX:MaxGCPauseMillis=30', '-XX:G1HeapRegionSize=8M', '-XX:+ParallelRefProcEnabled', '-XX:InitiatingHeapOccupancyPercent=20',
    // Minecraft ruft beim Weltwechsel selbst die Speicherreinigung auf. So läuft sie nebenbei statt als Standbild.
    '-XX:+ExplicitGCInvokesConcurrent', '-XX:+PerfDisableSharedMem',
    // Mit diesem Namen erkennen Grafiktreiber das Spiel und schalten ihre Minecraft-Optimierungen ein.
    '-XX:HeapDumpPath=MojangTricksIntelDriversForPerformance_javaw.exe_minecraft.exe.heapdump',
    `-Djava.library.path=${dirs.natives}`, `-Dlog4j.configurationFile=${logConfig}`, '-Dfile.encoding=UTF-8',
    '-cp', [...new Set(cp)].join(path.delimiter), FORGE.mainClass,
    ...FORGE.minecraftArguments.split(' ').map((a) => a.replace(/\$\{(\w+)\}/g, (_, k) => values[k])),
    '--width', '1280', '--height', '720'
  ];
}

function newestCrash(since) {
  const dir = path.join(dirs.game, 'crash-reports');
  if (!fs.existsSync(dir)) return null;
  return fs.readdirSync(dir).map((f) => path.join(dir, f)).filter((f) => fs.statSync(f).mtimeMs >= since).sort().pop() || null;
}

async function play(account, progress, onExit, ownerSecret) {
  if (game) throw new Error('Minecraft läuft schon.');
  if (!gameInstalled() || !findJava()) throw new Error('Bitte zuerst installieren.');
  await syncMods((n, all, name) => progress(`Prüfe ${name}`, n / all));
  // Die Mod soll dieselbe Sprache nehmen wie der Launcher.
  setLang(lang());
  applyOptions();
  applySplash();
  const started = Date.now();
  const out = fs.openSync(gameLog, 'w');
  const env = { ...process.env };
  // Fremde Java-Vorgaben vom PC können den Start verhindern.
  for (const k of ['_JAVA_OPTIONS', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS', 'CLASSPATH']) delete env[k];
  delete env.KANAME_OWNER;
  if (ownerSecret) env.KANAME_OWNER = ownerSecret;
  const child = spawn(findJava(), launchArgs(account), { cwd: dirs.game, env, detached: true, stdio: ['ignore', out, out] });
  fs.closeSync(out);
  await new Promise((resolve, reject) => {
    child.once('spawn', resolve);
    child.once('error', (e) => reject(new Error('Java konnte nicht gestartet werden: ' + e.message)));
  });
  game = child;
  child.unref();
  // Etwas Vorrang vor Programmen im Hintergrund, das glättet Ruckler.
  try {
    os.setPriority(child.pid, os.constants.priority.PRIORITY_ABOVE_NORMAL);
  } catch (e) {
    log('Priorität: ' + e.message);
  }
  log(`Spiel gestartet als ${account.name} (${account.token ? 'Microsoft' : 'offline'})`);
  child.on('exit', (code) => {
    game = null;
    const crash = newestCrash(started);
    log(`Spiel beendet, Code ${code}${crash ? ', Absturzbericht ' + crash : ''}`);
    onExit({ failed: code !== 0 || !!crash, crash });
  });
}

async function install(progress) {
  log('Installation gestartet');
  progress('Java 8 wird geladen', 0);
  await installJava((got, total) => total && progress('Java 8 wird geladen', (got / total) * 0.2));
  await installGame((text, v) => progress(text, 0.2 + v * 0.6));
  await syncMods((n, all, name) => progress(`Mod ${n} von ${all}: ${name}`, 0.8 + (n / all) * 0.19));
  applyOptions();
  applySplash();
  progress('Fertig', 1);
  log('Installation fertig');
}

function state() {
  return {
    installed: gameInstalled() && !!findJava(), running: !!game, theme: theme(), lang: lang(), optifine: customMods().some(isOptifine),
    config: config(), catalog: MODS, custom: customMods(), maxRam: Math.min(8, Math.max(2, Math.floor(os.totalmem() / 1024 ** 3 / 2)))
  };
}

module.exports = {
  dirs, logFile, gameLog, log, writeJson, state, install, play, saveConfig, setTheme, setLang, useSystemLang, addMod, removeMod, importOptifine, newestCrash
};
