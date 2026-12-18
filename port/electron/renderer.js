/* global window, document, fetch, Audio, AbortController */
const PET = window.pet;

const DEFAULTS = {
  title: '攒劲阴阳柳师·桌宠版',
  version: '1.6.6',
  site: 'https://liushi.amoe.cc',
  about: '★ 官方更新入口：官网查看更新 liushi.amoe.cc\n\n永久免费，仅供个人非商业娱乐。转发或制作教程须注明作者（抖音 @Sovane），禁止盈利或收费转卖。\n软件作者：Sovane（抖音 42859116501） · 形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。\n操作玩法：点头部听语录 · 点肚子喂油饼 · 三连击大笑 · 右键菜单',
  authorName: '作者 @Sovane',
  characterName: '柳师 @柳老丝',
  authorUrl: 'https://www.douyin.com/user/MS4wLjABAAAAJXb87bVdP1huFye0tasnMP2RoO_EuGyDTz_Mw2q-gDu9jNR4jGvPR8PXbExtKAzA',
  characterUrl: 'https://www.douyin.com/user/MS4wLjABAAAA1LYn9_WYaKFrA2pSpHfnpXP0GCHPlBPaJBZ1kEB7YyY',
  feedbackUrl: 'https://www.wenjuan.com/s/UZBZJvOMxQZ/',
  skinNames: '简洁 · 原版,简洁 · 石头眼镜,炕上 · 原版,炕上 · 石头眼镜',
  menuGroups: '1-9:动作;11-15:完整语录;16-21:吃油饼与说唱;22-27:分段语录;28-43:短句一;44-59:短句二;60-61:@style',
  backendUrl: 'http://127.0.0.1:8765',
  ttsEnabled: 'true'
};

function parseProperties(text) {
  const out = {};
  if (!text) return out;
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#') || line.startsWith('!')) continue;
    const eq = line.indexOf('=');
    if (eq <= 0) continue;
    const key = line.slice(0, eq).trim();
    let val = line.slice(eq + 1).trim();
    val = val.replace(/\\n/g, '\n').replace(/\\t/g, '\t').replace(/\\r/g, '\r');
    out[key] = val;
  }
  return out;
}

let MOD = {};
const M = (k, d) => (MOD[k] !== undefined && MOD[k] !== '') ? MOD[k] : d;
const mNum = (k, d) => { const n = parseInt(M(k, String(d)), 10); return Number.isFinite(n) ? n : d; };
const mDbl = (k, d) => { const n = parseFloat(M(k, String(d))); return Number.isFinite(n) ? n : d; };
function mInts(k, def) {
  const s = M(k, '');
  if (!s) return def;
  const out = [];
  for (const part of s.split(',')) {
    const p = part.trim();
    if (!p) continue;
    const dash = p.indexOf('-');
    if (dash > 0) {
      const a = parseInt(p.slice(0, dash), 10), b = parseInt(p.slice(dash + 1), 10);
      if (Number.isFinite(a) && Number.isFinite(b)) for (let i = a; i <= b; i++) out.push(i);
    } else {
      const n = parseInt(p, 10);
      if (Number.isFinite(n)) out.push(n);
    }
  }
  return out.length ? out : def;
}
function range(a, b) { const out = []; for (let i = a; i <= b; i++) out.push(i); return out; }

const elStage = document.getElementById('stage');
const elPet = document.getElementById('pet');
const elBubble = document.getElementById('bubble');
const elModal = document.getElementById('modal');
const elModalTitle = document.getElementById('modal-title');
const elModalBody = document.getElementById('modal-body');
const elModalInput = document.getElementById('modal-input');
const elModalCheckRow = document.getElementById('modal-check-row');
const elModalCheck = document.getElementById('modal-check');
const elModalOk = document.getElementById('modal-ok');
const elModalCancel = document.getElementById('modal-cancel');

let rows = [];
let names = [];
let cfg = {};
let profile = 0;
let autostart = false;

let style = 0, id = 0, slot = 0, food = 0, startTime = 0, silent = false, exiting = false;
let caption = '';
let currentKey = '';
let bubbleUntil = 0;
let bubbleText = '';
let currentAudio = null;
const chatHistory = [];
let lastEventId = 0;
let firstPoll = true;
let polling = false;
let taps = 0;
let belly = false;
let tapTimer = null;
let dragging = false, moved = false, pressScreen = null;
let zoom = 1;

const MASKED = new Set(['entry', 'tea', 'oil', 'combo', 'eat1', 'eat6', 'eat7', 'kang', 'exit']);

function frameKey(st, name) {
  if (MASKED.has(name)) st &= 1;
  return `s${st}${name}_`;
}

function go(n) {
  if (exiting) return;
  id = n;
  exiting = n === 10;
  caption = '';
  playVoice(n);
  startTime = performance.now();
}

function playVoice(n) {
  const row = rows[n];
  if (currentAudio) { try { currentAudio.pause(); } catch (_) {} currentAudio = null; }
  if (silent || !row || row[3] !== '1') return;
  try {
    const a = new Audio(`liushi://asset/v${n}`);
    currentAudio = a;
    a.play().catch(() => {});
  } catch (_) {}
}

function tapPets(t, isBelly) {
  if (t >= 3) { go(mNum('tap.triple.id', 9)); return; }
  if (isBelly) {
    const seq = mInts('tap.belly.sequence', [16, 17, 18]);
    go(seq[food++ % seq.length]);
    return;
  }
  if (Math.random() < mDbl('tap.kang.chance', 0.18)) {
    go(mNum('tap.kang.id', 8));
  } else {
    const pool = mInts('tap.short.pool', range(28, 59));
    go(pool[Math.floor(Math.random() * pool.length)]);
  }
}

function tick() {
  let elapsed = performance.now() - startTime;
  const row = rows[id];
  if (!row) return null;
  const dur = parseInt(row[2], 10) || 0;
  if (elapsed >= dur) {
    if (exiting) { PET.quit(); return null; }
    if (id === 0) {
      const idle = mInts('idle.sequence', [60, 3, 2, 4, 5, 6, 7]);
      go(idle[slot++ % idle.length]);
    } else {
      go(0);
    }
    elapsed = 0;
  }
  const r = rows[id];
  for (let i = 5; i < r.length; i++) {
    const colon = r[i].indexOf(':');
    if (colon < 0) continue;
    if (elapsed < parseInt(r[i].slice(0, colon), 10)) break;
    caption = r[i].slice(colon + 1);
  }
  const frames = parseInt(r[1], 10) || 1;
  return frameKey(style, r[0]) + Math.floor(elapsed / 100) % frames;
}

function showBubble(text, ms) {
  bubbleText = text || '';
  bubbleUntil = performance.now() + (ms || 3000);
  elBubble.textContent = bubbleText;
  elBubble.classList.remove('hidden');
}

function speak(text) {
  if (!text || M('tts.enabled', 'true') !== 'true') return;
  fetch(M('backend.url', DEFAULTS.backendUrl).replace(/\/$/, '') + '/api/tts', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ text })
  }).then(r => r.ok ? r.blob() : null).then(blob => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    const a = new Audio(url);
    a.play().catch(() => {});
    setTimeout(() => URL.revokeObjectURL(url), 20000);
  }).catch(() => {});
}

function backendBase() {
  return M('backend.url', DEFAULTS.backendUrl).replace(/\/$/, '');
}

async function backendJson(path, options, timeoutMs) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs || 5000);
  try {
    const res = await fetch(backendBase() + path, Object.assign({ signal: ctrl.signal }, options || {}));
    if (!res.ok) return null;
    return await res.json();
  } catch (_) {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

async function sendChat(message) {
  showBubble('让俺想想……', 10000);
  const data = await backendJson('/api/chat', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, history: chatHistory })
  }, 45000);
  if (!data) { showBubble('后端没开，俺这会儿说不成话（先运行 ./start-backend.sh）', 7000); return; }
  if (chatHistory.length >= 20) chatHistory.splice(0, 2);
  chatHistory.push({ role: 'user', content: message });
  chatHistory.push({ role: 'assistant', content: data.reply });
  const ms = Math.min(15000, Math.max(5000, (data.reply || '').length * 220));
  showBubble(data.reply || '……', ms);
  speak(data.reply);
}

async function pollEvents() {
  if (polling) return;
  polling = true;
  try {
    const data = await backendJson('/api/events?since=' + lastEventId, null, 2500);
    if (!data) return;
    if (firstPoll) { firstPoll = false; lastEventId = data.last || 0; return; }
    if (Array.isArray(data.events) && data.events.length) {
      lastEventId = data.last || lastEventId;
      for (const ev of data.events) {
        if (!ev.text) continue;
        showBubble(ev.text, 9000);
        speak(ev.text);
      }
    } else {
      lastEventId = data.last || lastEventId;
    }
  } finally {
    polling = false;
  }
}

function openModal(opts) {
  return new Promise(resolve => {
    elModalTitle.textContent = opts.title || '';
    elModalBody.textContent = opts.body || '';
    elModalBody.classList.toggle('hidden', !opts.body);
    elModalInput.classList.toggle('hidden', !opts.input);
    elModalInput.value = opts.defaultValue || '';
    elModalInput.placeholder = opts.placeholder || '';
    elModalCheckRow.classList.toggle('hidden', !opts.checkbox);
    elModalCheckRow.childNodes[elModalCheckRow.childNodes.length - 1].textContent = ' ' + (opts.checkbox || '下次不再显示');
    elModalCheck.checked = false;
    elModalCancel.classList.toggle('hidden', opts.showCancel === false);
    elModalOk.textContent = opts.okText || '确定';
    elModal.classList.remove('hidden');
    const finish = (result) => {
      elModal.classList.add('hidden');
      elModalOk.onclick = null;
      elModalCancel.onclick = null;
      elModalInput.onkeydown = null;
      resolve(result);
    };
    elModalOk.onclick = () => finish(opts.input ? { value: elModalInput.value, checked: elModalCheck.checked } : { value: '', checked: elModalCheck.checked });
    elModalCancel.onclick = () => finish(null);
    if (opts.input) {
      elModalInput.focus();
      elModalInput.onkeydown = (e) => {
        if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); elModalOk.click(); }
        if (e.key === 'Escape') finish(null);
      };
    }
  });
}

function showAbout(startup) {
  return openModal({
    title: `${M('app.title', DEFAULTS.title)} v${M('app.version', DEFAULTS.version)}`,
    body: M('app.about', DEFAULTS.about),
    checkbox: startup ? '下次不再显示' : null,
    showCancel: !!startup,
    okText: startup ? '知道了' : '关闭'
  });
}

async function setZoom(z) {
  zoom = Math.max(0.5, Math.min(2, z));
  elStage.style.transform = `scale(${zoom})`;
  await PET.resizeWindow(zoom);
  cfg.zoom = zoom;
  showBubble('画面缩放 ' + Math.round(zoom * 100) + '%', 1500);
}

function parseGroups() {
  const spec = M('menu.groups', DEFAULTS.menuGroups);
  const groups = [];
  const styleExtra = [];
  if (!spec) return { groups, styleExtra };
  for (const part of spec.split(';')) {
    const colon = part.indexOf(':');
    if (colon <= 0) continue;
    const rangePart = part.slice(0, colon).trim();
    const title = part.slice(colon + 1).trim();
    const dash = rangePart.indexOf('-');
    let from, to;
    if (dash > 0) { from = parseInt(rangePart.slice(0, dash), 10); to = parseInt(rangePart.slice(dash + 1), 10); }
    else { from = to = parseInt(rangePart, 10); }
    if (!Number.isFinite(from) || !Number.isFinite(to)) continue;
    const items = [];
    for (let i = from; i <= to && i < rows.length; i++) {
      const it = { label: rows[i][4] || ('动作 ' + i), action: 'go:' + i };
      if (title === '@style') styleExtra.push(it);
      else items.push(it);
    }
    if (title !== '@style' && items.length) groups.push({ label: title, submenu: items });
  }
  return { groups, styleExtra };
}

function buildMenuSpec() {
  const { groups, styleExtra } = parseGroups();
  const styleSubmenu = names.map((n, i) => ({
    label: n, type: 'radio', groupId: 'style', checked: style === i, action: 'style:' + i
  })).concat(styleExtra);
  const more = [
    { label: 'AI 对话...', action: 'chat' },
    { label: '添加提醒...', action: 'remind' },
    { label: '专注计时...', action: 'timer' },
    { type: 'separator' },
    { label: '放大画面 (+10%)', action: 'zoom-in' },
    { label: '缩小画面 (-10%)', action: 'zoom-out' },
    { label: '重置缩放 (100%)', action: 'zoom-reset' },
    { label: '窗口归位', action: 'reset-pos' },
    { label: '锁定位置', type: 'checkbox', checked: !!cfg.locked, action: 'lock' }
  ];
  if (cfg.autostartSupported) {
    more.push({ label: '开机自启（下次登录生效）', type: 'checkbox', checked: !!cfg.autostartEnabled, action: 'autostart' });
  }
  return [
    { label: '切换形象', submenu: styleSubmenu },
    ...groups,
    { label: '扩展功能', submenu: more },
    { label: '窗口置顶', type: 'checkbox', checked: cfg.alwaysOnTop !== false, action: 'top' },
    { label: '再来一只', action: 'spawn' },
    { label: '只看字幕', type: 'checkbox', checked: silent, action: 'silent' },
    { label: '前往官网查看更新 ↗', action: 'site' },
    { label: '关于' + M('app.title', DEFAULTS.title), action: 'about' },
    { label: '退出', action: 'exit' }
  ];
}

async function handleMenuAction(payload) {
  const action = payload.action;
  const checked = payload.checked;
  if (action.startsWith('go:')) { go(parseInt(action.slice(3), 10)); return; }
  if (action.startsWith('style:')) {
    style = parseInt(action.slice(6), 10) & 3;
    cfg.style = style;
    await PET.setConfig({ style });
    go(0);
    return;
  }
  switch (action) {
    case 'chat': {
      const r = await openModal({ title: '和' + M('app.title', DEFAULTS.title) + '聊天', input: true, placeholder: '想聊点啥？' });
      if (r && r.value.trim()) sendChat(r.value.trim());
      break;
    }
    case 'remind': {
      const r = await openModal({ title: '添加提醒', input: true, placeholder: 'HH:MM 内容（每天重复）', defaultValue: '09:30 ' });
      if (!r) break;
      const m = r.value.trim().match(/^(\d{1,2}):(\d{2})\s+(.+)$/);
      if (!m || parseInt(m[1], 10) > 23 || parseInt(m[2], 10) > 59) { showBubble('格式不对哦，要写成 HH:MM 内容', 4000); break; }
      const time = `${String(m[1]).padStart(2, '0')}:${m[2]}`;
      const data = await backendJson('/api/reminders', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ time, text: m[3].trim(), repeat: 'daily' })
      }, 5000);
      showBubble(data ? `记下了：每天 ${time} 提醒你「${m[3].trim()}」` : '后端没开，提醒没加上', 6000);
      break;
    }
    case 'timer': {
      const r = await openModal({ title: '专注计时', input: true, placeholder: '分钟（1-240）', defaultValue: '25' });
      if (!r) break;
      const minutes = parseInt(r.value.trim(), 10);
      if (!Number.isFinite(minutes) || minutes < 1 || minutes > 240) { showBubble('范围是 1-240 分钟', 3000); break; }
      const data = await backendJson('/api/timers', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ minutes, label: '专注' })
      }, 5000);
      showBubble(data ? `专注开始，${minutes} 分钟后提醒你` : '后端没开，计时没启动', 5000);
      break;
    }
    case 'zoom-in': await setZoom(zoom * 1.1); break;
    case 'zoom-out': await setZoom(zoom / 1.1); break;
    case 'zoom-reset': await setZoom(1); break;
    case 'reset-pos': await PET.resetPosition(); showBubble('回来啦～', 1500); break;
    case 'lock':
      cfg.locked = !!checked;
      await PET.setConfig({ locked: cfg.locked });
      showBubble(cfg.locked ? '位置已锁定' : '位置已解锁', 1500);
      break;
    case 'top':
      cfg.alwaysOnTop = !!checked;
      await PET.setAlwaysOnTop(cfg.alwaysOnTop);
      await PET.setConfig({ alwaysOnTop: cfg.alwaysOnTop });
      break;
    case 'autostart': {
      const ok = await PET.setAutostart(!!checked);
      cfg.autostartEnabled = ok && !!checked;
      showBubble(ok ? (checked ? '已开启开机自启' : '已关闭开机自启') : '设置开机自启失败', 2500);
      break;
    }
    case 'spawn':
      PET.spawnAnother();
      showBubble('又喊来一位伙伴～', 2500);
      break;
    case 'silent':
      silent = !!checked;
      if (silent && currentAudio) { try { currentAudio.pause(); } catch (_) {} }
      break;
    case 'site': PET.openUrl(M('app.site', DEFAULTS.site)); break;
    case 'about': showAbout(false); break;
    case 'exit': go(10); break;
    default: break;
  }
}

function setupInput() {
  document.addEventListener('contextmenu', (e) => {
    e.preventDefault();
    PET.showMenu(buildMenuSpec());
  });
  document.addEventListener('pointerdown', (e) => {
    if (e.button !== 0) return;
    if (!elModal.classList.contains('hidden')) return;
    dragging = true;
    moved = false;
    pressScreen = { x: e.screenX, y: e.screenY };
    PET.dragStart({ screenX: e.screenX, screenY: e.screenY });
  });
  document.addEventListener('pointermove', (e) => {
    if (!dragging) return;
    const dx = e.screenX - pressScreen.x, dy = e.screenY - pressScreen.y;
    if (!moved && Math.hypot(dx, dy) > 5) moved = true;
    if (moved) PET.dragMove({ screenX: e.screenX, screenY: e.screenY });
  });
  document.addEventListener('pointerup', (e) => {
    if (!dragging) return;
    dragging = false;
    if (moved) { PET.dragEnd(); return; }
    if (e.button === 0) {
      const y = e.clientY / zoom;
      belly = y > 207 && y < 314;
      taps++;
      clearTimeout(tapTimer);
      tapTimer = setTimeout(() => { tapPets(taps, belly); taps = 0; }, 340);
    }
  });
  PET.onMenuAction((payload) => { handleMenuAction(payload).catch(() => {}); });
}

function startLoop() {
  setInterval(() => {
    const key = tick();
    if (key && key !== currentKey) {
      currentKey = key;
      elPet.src = `liushi://asset/${key}`;
    }
    if (performance.now() < bubbleUntil) {
      elBubble.classList.remove('hidden');
    } else if (caption) {
      elBubble.textContent = caption;
      elBubble.classList.remove('hidden');
    } else {
      elBubble.classList.add('hidden');
    }
  }, 50);
  setInterval(pollEvents, 2000);
}

async function boot() {
  const q = new URLSearchParams(location.search);
  profile = parseInt(q.get('profile') || '0', 10) || 0;
  autostart = q.get('autostart') === '1';
  cfg = await PET.getConfig();

  try {
    const modRes = await fetch('liushi://asset/mod.properties');
    if (modRes.ok) MOD = parseProperties(await modRes.text());
  } catch (_) {}
  const idxRes = await fetch('liushi://asset/index');
  rows = (await idxRes.text()).split('\n').filter(Boolean).map(l => l.split('\t'));
  names = M('skins.names', DEFAULTS.skinNames).split(',');
  style = (cfg.style || 0) & 3;
  zoom = Math.max(0.5, Math.min(2, cfg.zoom || 1));
  elStage.style.transform = `scale(${zoom})`;
  document.title = M('app.title', DEFAULTS.title);

  setupInput();

  if (!autostart && !cfg.welcomeSeen) {
    const res = await showAbout(true);
    if (res) {
      if (res.checked) {
        cfg.hideNotice = true;
        await PET.setConfig({ hideNotice: true, welcomeSeen: true });
      } else {
        await PET.setConfig({ welcomeSeen: true });
      }
    }
  }

  const startId = mNum('start.id', 1);
  id = startId;
  go(startId < 0 || startId >= rows.length ? 1 : startId);
  startLoop();
}

boot().catch((e) => {
  document.body.innerHTML = `<pre style="color:#900;font-size:11px;white-space:pre-wrap">${String(e)}</pre>`;
});
