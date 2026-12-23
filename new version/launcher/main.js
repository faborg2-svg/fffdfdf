const { app, BrowserWindow, ipcMain, shell, dialog, safeStorage, session } = require('electron');
const fs = require('fs');
const path = require('path');
const core = require('./lib/core');
const auth = require('./lib/auth');
const online = require('./lib/online');

const PAGES = {
  optifine: 'https://optifine.net/adloadx?f=OptiFine_1.8.9_HD_U_M5.jar'
};
let win;
let busy = false;
let lastCrash = null;

const send = (channel, data) => {
  if (win && !win.isDestroyed()) win.webContents.send(channel, data);
};
const fullState = () => ({ ...core.state(), account: auth.publicState(), online: online.state() });

const progress = (text, value) => send('progress', { text, value });

const vault = {
  encrypt: (text) => {
    if (!safeStorage.isEncryptionAvailable()) throw new Error('Windows kann die Anmeldung gerade nicht sicher speichern.');
    return safeStorage.encryptString(text).toString('base64');
  },
  decrypt: (data) => safeStorage.decryptString(Buffer.from(data, 'base64'))
};
auth.useVault(vault);

/** Im Online-Bereich gilt immer der gerade gewählte Spielername. */
function identify() {
  const a = auth.publicState();
  online.identify(a.name ? { name: a.name, uuid: a.uuid } : null);
}
online.events.on('change', () => send('online', online.state()));

/** Zeigt die echte Microsoft-Seite in einem eigenen, abgeschotteten Fenster. */
function microsoftWindow(url, redirect) {
  return new Promise((resolve) => {
    const ses = session.fromPartition('microsoft-login');
    const w = new BrowserWindow({
      parent: win, modal: true, width: 520, height: 700, title: 'Microsoft-Anmeldung', autoHideMenuBar: true, backgroundColor: '#ffffff',
      webPreferences: { session: ses, sandbox: true, contextIsolation: true, nodeIntegration: false }
    });
    let result = null;
    const check = (event, target) => {
      if (!target.startsWith(redirect)) return;
      if (event && event.preventDefault) event.preventDefault();
      result = target;
      // Erst nach dem laufenden Ereignis schließen, sonst kann Electron abstürzen.
      setImmediate(() => !w.isDestroyed() && w.close());
    };
    w.webContents.on('will-redirect', check);
    w.webContents.on('will-navigate', check);
    w.webContents.on('did-navigate', check);
    w.webContents.setWindowOpenHandler(({ url: target }) => {
      if (target.startsWith('https://')) shell.openExternal(target);
      return { action: 'deny' };
    });
    w.webContents.on('page-title-updated', (e) => {
      e.preventDefault();
      try {
        w.setTitle('Microsoft-Anmeldung: ' + new URL(w.webContents.getURL()).host);
      } catch { /* Seite lädt noch */ }
    });
    w.on('closed', () => {
      ses.clearStorageData().catch(() => {});
      resolve(result);
    });
    w.loadURL(url).catch(() => {});
  });
}

/** Jede Aktion liefert { ok, ... }. Fehler landen lesbar in der Oberfläche und im Log. */
function handle(name, fn, exclusive) {
  ipcMain.handle(name, async (_e, arg) => {
    if (exclusive && busy) return { ok: false, error: 'Es läuft noch etwas. Bitte kurz warten.' };
    if (exclusive) busy = true;
    try {
      const result = (await fn(arg)) || {};
      identify();
      return { ok: true, ...result, state: fullState() };
    } catch (e) {
      core.log(`${name}: ${e.stack || e.message}`);
      return { ok: false, error: e.message, state: fullState() };
    } finally {
      if (exclusive) busy = false;
    }
  });
}

handle('state', () => ({ imported: core.importOptifine(app.getPath('downloads')) }));
handle('install', () => core.install(progress), true);
handle('play', async () => {
  progress('Anmeldung wird geprüft', 0);
  const account = await auth.current();
  await core.play(account, progress, (result) => {
    lastCrash = result.crash;
    if (win && !win.isDestroyed()) {
      win.restore();
      send('game-exit', { failed: result.failed, crash: !!result.crash });
    }
  }, online.secret());
  win.minimize();
}, true);
handle('login', async () => ({ done: await auth.login(microsoftWindow) }), true);
handle('logout', () => auth.logout());
handle('offline', (name) => auth.useOffline(String(name || '')));
handle('use-microsoft', () => auth.useMicrosoft());
handle('skin', async () => ({ url: await auth.skinUrl() }));
handle('theme', (id) => core.setTheme(String(id)));
handle('lang', (id) => core.setLang(String(id)));
handle('config', async (patch) => {
  core.saveConfig(patch || {});
});
handle('chat', (text) => online.say(text));
handle('visible', (on) => online.setVisible(!!on));
handle('owner-register', (data) => online.register(data || {}));
handle('owner-login', (data) => online.login(data || {}));
handle('owner-logout', () => online.logout());
handle('owner-edit', (data) => online.edit(data || {}));
handle('add-mod', async () => {
  const res = await dialog.showOpenDialog(win, {
    title: core.state().lang === 'en' ? 'Choose a mod for 1.8.9' : 'Mod für 1.8.9 auswählen', filters: [{ name: 'Minecraft-Mod', extensions: ['jar'] }], properties: ['openFile', 'multiSelections']
  });
  res.filePaths.forEach(core.addMod);
});
handle('remove-mod', (name) => core.removeMod(String(name)));
handle('page', async (key) => {
  if (PAGES[key]) await shell.openExternal(PAGES[key]);
});
handle('folder', async () => {
  fs.mkdirSync(core.dirs.game, { recursive: true });
  await shell.openPath(core.dirs.game);
});
handle('log', async () => {
  core.log('Log geöffnet');
  await shell.openPath(core.logFile);
});
handle('gamelog', async () => {
  if (await shell.openPath(core.gameLog)) throw new Error('Es gibt noch kein Spiel-Log. Starte Minecraft zuerst.');
});
handle('crash', async () => {
  if (lastCrash) await shell.openPath(lastCrash);
});
handle('shortcut', async () => {
  const file = path.join(app.getPath('desktop'), 'Kaname Strike.lnk');
  const ok = process.platform === 'win32' && shell.writeShortcutLink(file, 'create', { target: process.execPath, args: `"${__dirname}"`, cwd: __dirname, icon: path.join(__dirname, 'renderer', 'icon.ico'), iconIndex: 0, description: 'Kaname Strike' });
  if (!ok) throw new Error('Verknüpfung konnte nicht erstellt werden.');
});

if (!app.requestSingleInstanceLock()) app.quit();
else {
  app.on('second-instance', () => {
    if (win.isMinimized()) win.restore();
    win.focus();
  });
  app.whenReady().then(() => {
    core.useSystemLang(app.getLocale());
    online.start({ vault: safeStorage.isEncryptionAvailable() ? vault : null });
    identify();
    core.log(`Launcher 8.0 gestartet (${process.platform}, Electron ${process.versions.electron})`);
    win = new BrowserWindow({
      width: 1200, height: 740, minWidth: 940, minHeight: 640, icon: path.join(__dirname, 'renderer', 'icon.png'),
      titleBarStyle: 'hidden', titleBarOverlay: { color: '#00000000', symbolColor: '#ffffff', height: 44 }, backgroundColor: '#0b101c', title: 'Kaname Strike', autoHideMenuBar: true,
      webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, sandbox: true }
    });
    win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
    win.webContents.on('will-navigate', (e) => e.preventDefault());
    win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  });
  app.on('window-all-closed', () => {
    online.stop();
    // Kurz warten, damit sich der Launcher noch abmelden kann.
    setTimeout(() => app.quit(), 250);
  });
}
