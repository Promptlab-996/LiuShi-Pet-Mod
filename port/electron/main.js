const { app, BrowserWindow, ipcMain, protocol, net, Menu, screen, shell } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const { spawn } = require('child_process');
const { pathToFileURL } = require('url');

protocol.registerSchemesAsPrivileged([
  { scheme: 'liushi', privileges: { standard: true, secure: true, supportFetchAPI: true, stream: true, corsEnabled: true } }
]);
app.commandLine.appendSwitch('autoplay-policy', 'no-user-gesture-required');

const TYPE = 'liushi-electron';
const AUTOSTART_LABEL = 'com.sovane.liushi-electron';

function argValue(name) {
  const prefix = '--' + name + '=';
  const hit = process.argv.find(a => a.startsWith(prefix));
  return hit ? hit.slice(prefix.length) : null;
}
function hasArg(name) {
  return process.argv.includes('--' + name);
}

const profile = Math.max(0, parseInt(argValue('profile') || '0', 10) || 0);
let assetsDir = argValue('assets') || process.env.LIUSHI_ASSETS || path.resolve(__dirname, '..', '..', 'assets');
let packDir = argValue('pack') || process.env.LIUSHI_PACK || '';
assetsDir = path.resolve(assetsDir);
if (packDir) {
  packDir = path.resolve(packDir);
  if (!fs.existsSync(packDir)) packDir = '';
}

let win = null;
let cfg = null;
let cfgFile = null;
let dragStart = null;

function defaultPos(zoom) {
  const wa = screen.getPrimaryDisplay().workArea;
  const w = Math.round(256 * zoom), h = Math.round(366 * zoom);
  return {
    x: wa.x + wa.width - w - 9 - 36 * (profile % 5),
    y: wa.y + wa.height - h - 8
  };
}
function clampPos(x, y, zoom) {
  const wa = screen.getPrimaryDisplay().workArea;
  const w = Math.round(256 * zoom), h = Math.round(366 * zoom);
  return {
    x: Math.max(wa.x, Math.min(x, wa.x + wa.width - w)),
    y: Math.max(wa.y, Math.min(y, wa.y + wa.height - h))
  };
}
function loadConfig() {
  const base = app.getPath('userData');
  cfgFile = path.join(base, profile > 0 ? `config-p${profile}.json` : 'config.json');
  let data = {};
  try { data = JSON.parse(fs.readFileSync(cfgFile, 'utf8')); } catch (_) {}
  cfg = Object.assign({ zoom: 1, style: 0, alwaysOnTop: true, locked: false, welcomeSeen: false }, data);
  return cfg;
}
function saveConfig() {
  try { fs.writeFileSync(cfgFile, JSON.stringify(cfg)); } catch (_) {}
}

function withCors(resp) {
  const headers = new Headers(resp.headers);
  headers.set('Access-Control-Allow-Origin', '*');
  headers.set('Access-Control-Allow-Headers', '*');
  return new Response(resp.body, { status: resp.status, statusText: resp.statusText, headers });
}

function registerAssetProtocol() {
  protocol.handle('liushi', async (request) => {
    try {
      const u = new URL(request.url);
      const name = decodeURIComponent(u.pathname.replace(/^\/+/, ''));
      if (!/^[A-Za-z0-9._-]+$/.test(name)) return withCors(new Response('bad name', { status: 400 }));
      let file = null;
      if (packDir) {
        const p = path.join(packDir, name);
        if (p.startsWith(packDir + path.sep) && fs.existsSync(p)) file = p;
      }
      if (!file) {
        const p = path.join(assetsDir, name);
        if (p.startsWith(assetsDir + path.sep) && fs.existsSync(p)) file = p;
      }
      if (!file) return withCors(new Response('not found', { status: 404 }));
      const res = await net.fetch(pathToFileURL(file).toString());
      return withCors(res);
    } catch (e) {
      return withCors(new Response(String(e), { status: 500 }));
    }
  });
}

function applySizeAndPos(x, y, zoom) {
  if (!win) return;
  const w = Math.round(256 * zoom), h = Math.round(366 * zoom);
  const p = clampPos(Math.round(x), Math.round(y), zoom);
  win.setBounds({ x: p.x, y: p.y, width: w, height: h });
  cfg.x = p.x; cfg.y = p.y; saveConfig();
}

function createWindow() {
  loadConfig();
  const zoom = Math.max(0.5, Math.min(2, cfg.zoom || 1));
  const w = Math.round(256 * zoom), h = Math.round(366 * zoom);
  let x = cfg.x, y = cfg.y;
  if (x == null || y == null) {
    const p = defaultPos(zoom);
    x = p.x; y = p.y;
  }
  const p = clampPos(x, y, zoom);
  cfg.x = p.x; cfg.y = p.y;

  win = new BrowserWindow({
    width: w, height: h, x: p.x, y: p.y,
    frame: false, transparent: true, hasShadow: false, resizable: false,
    alwaysOnTop: cfg.alwaysOnTop !== false, skipTaskbar: true, fullscreenable: false,
    backgroundColor: '#00000000',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      backgroundThrottling: false
    }
  });
  win.setAlwaysOnTop(cfg.alwaysOnTop !== false, 'floating');
  win.loadFile(path.join(__dirname, 'index.html'), {
    query: { profile: String(profile), autostart: hasArg('autostart') ? '1' : '0' }
  });
  win.on('closed', () => { win = null; });
}

function menuTemplate(spec) {
  if (!Array.isArray(spec)) return [];
  return spec.map(it => {
    if (!it) return { type: 'separator' };
    if (it.type === 'separator') return { type: 'separator' };
    const out = { label: it.label };
    if (it.type === 'checkbox' || it.type === 'radio') {
      out.type = it.type;
      out.checked = !!it.checked;
      if (it.groupId) out.groupId = it.groupId;
    }
    if (Array.isArray(it.submenu)) out.submenu = menuTemplate(it.submenu);
    if (it.action) {
      out.click = (item) => {
        if (!win) return;
        const payload = { action: it.action };
        if (it.type === 'checkbox' || it.type === 'radio') payload.checked = !!item.checked;
        win.webContents.send('menu-action', payload);
      };
    }
    return out;
  });
}

function plistPath() {
  return path.join(os.homedir(), 'Library', 'LaunchAgents', AUTOSTART_LABEL + '.plist');
}
function autostartEnabled() {
  return process.platform === 'darwin' && fs.existsSync(plistPath());
}
function setAutostart(enabled) {
  if (process.platform !== 'darwin') return false;
  const file = plistPath();
  try {
    if (!enabled) {
      if (fs.existsSync(file)) fs.unlinkSync(file);
      return true;
    }
    fs.mkdirSync(path.dirname(file), { recursive: true });
    let args;
    if (app.isPackaged) args = [process.execPath, '--autostart'];
    else args = [process.execPath, app.getAppPath(), '--autostart'];
    const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    const xml = `<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
  <key>Label</key><string>${esc(AUTOSTART_LABEL)}</string>
  <key>ProgramArguments</key><array>
${args.map(a => `    <string>${esc(a)}</string>`).join('\n')}
  </array>
  <key>RunAtLoad</key><true/>
  <key>KeepAlive</key><false/>
</dict></plist>
`;
    fs.writeFileSync(file, xml, 'utf8');
    return true;
  } catch (_) {
    return false;
  }
}

ipcMain.handle('get-config', () => ({
  ...cfg,
  profile,
  autostartSupported: process.platform === 'darwin',
  autostartEnabled: autostartEnabled(),
  platform: process.platform
}));
ipcMain.handle('set-config', (_e, patch) => {
  Object.assign(cfg, patch || {});
  saveConfig();
  return cfg;
});
ipcMain.on('drag-start', (_e, p) => {
  if (!win) return;
  const b = win.getBounds();
  dragStart = { sx: p.screenX, sy: p.screenY, wx: b.x, wy: b.y };
});
ipcMain.on('drag-move', (_e, p) => {
  if (!win || !dragStart || cfg.locked) return;
  win.setPosition(Math.round(dragStart.wx + p.screenX - dragStart.sx), Math.round(dragStart.wy + p.screenY - dragStart.sy));
});
ipcMain.on('drag-end', () => {
  if (!win) return;
  const b = win.getBounds();
  const p = clampPos(b.x, b.y, cfg.zoom || 1);
  win.setPosition(p.x, p.y);
  cfg.x = p.x; cfg.y = p.y; saveConfig();
  dragStart = null;
});
ipcMain.handle('resize-window', (_e, zoom) => {
  if (!win) return null;
  zoom = Math.max(0.5, Math.min(2, Number(zoom) || 1));
  cfg.zoom = zoom;
  const b = win.getBounds();
  applySizeAndPos(b.x, b.y, zoom);
  return { x: cfg.x, y: cfg.y, zoom };
});
ipcMain.handle('reset-position', () => {
  if (!win) return null;
  const zoom = cfg.zoom || 1;
  const p = defaultPos(zoom);
  applySizeAndPos(p.x, p.y, zoom);
  return p;
});
ipcMain.handle('set-always-on-top', (_e, top) => {
  cfg.alwaysOnTop = !!top;
  saveConfig();
  if (win) win.setAlwaysOnTop(!!top, 'floating');
  return cfg.alwaysOnTop;
});
ipcMain.on('show-menu', (_e, spec) => {
  if (!win) return;
  const menu = Menu.buildFromTemplate(menuTemplate(spec));
  menu.popup({ window: win });
});
ipcMain.on('open-url', (_e, url) => {
  if (typeof url === 'string' && /^https?:\/\//.test(url)) shell.openExternal(url);
});
ipcMain.on('quit', () => app.quit());
ipcMain.on('spawn-another', () => {
  const next = 1 + Math.floor(Math.random() * 8);
  const args = [];
  if (!app.isPackaged) args.push(app.getAppPath());
  args.push('--autostart', '--profile=' + next);
  if (argValue('assets')) args.push('--assets=' + argValue('assets'));
  if (argValue('pack')) args.push('--pack=' + argValue('pack'));
  try {
    spawn(process.execPath, args, { detached: true, stdio: 'ignore' }).unref();
    return true;
  } catch (_) {
    return false;
  }
});
ipcMain.handle('autostart-set', (_e, enabled) => setAutostart(!!enabled));

app.whenReady().then(() => {
  registerAssetProtocol();
  createWindow();
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on('window-all-closed', () => app.quit());
