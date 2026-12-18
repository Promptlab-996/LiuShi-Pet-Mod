const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('pet', {
  getConfig: () => ipcRenderer.invoke('get-config'),
  setConfig: (patch) => ipcRenderer.invoke('set-config', patch),
  dragStart: (p) => ipcRenderer.send('drag-start', p),
  dragMove: (p) => ipcRenderer.send('drag-move', p),
  dragEnd: () => ipcRenderer.send('drag-end'),
  resizeWindow: (zoom) => ipcRenderer.invoke('resize-window', zoom),
  resetPosition: () => ipcRenderer.invoke('reset-position'),
  setAlwaysOnTop: (top) => ipcRenderer.invoke('set-always-on-top', top),
  showMenu: (spec) => ipcRenderer.send('show-menu', spec),
  onMenuAction: (cb) => ipcRenderer.on('menu-action', (_e, payload) => cb(payload)),
  openUrl: (url) => ipcRenderer.send('open-url', url),
  quit: () => ipcRenderer.send('quit'),
  spawnAnother: () => ipcRenderer.send('spawn-another'),
  setAutostart: (enabled) => ipcRenderer.invoke('autostart-set', enabled)
});
