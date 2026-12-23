const { contextBridge, ipcRenderer } = require('electron');
const ALLOWED = ['state', 'install', 'play', 'config', 'theme', 'lang', 'login', 'logout', 'offline', 'use-microsoft', 'skin', 'add-mod', 'remove-mod', 'page', 'folder', 'log', 'gamelog', 'crash', 'shortcut', 'chat', 'visible',
  'owner-register', 'owner-login', 'owner-logout', 'owner-edit'];
contextBridge.exposeInMainWorld('kaname', {
  call: (name, arg) => (ALLOWED.includes(name) ? ipcRenderer.invoke(name, arg) : Promise.reject(new Error('Unbekannt'))),
  onProgress: (fn) => ipcRenderer.on('progress', (_e, p) => fn(p)),
  onOnline: (fn) => ipcRenderer.on('online', (_e, s) => fn(s)),
  onExit: (fn) => ipcRenderer.on('game-exit', (_e, r) => fn(r))
});
