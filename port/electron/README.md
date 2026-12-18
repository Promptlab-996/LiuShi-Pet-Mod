# Electron 移植版

与 Java 版共用同一套 `assets/`、`packs/`、`index` 与 `mod.properties` 配置。

```sh
npm install
npm start                                  # 使用底座资源
npm run start:demo                         # 使用 packs/demo-neko 换皮包
npx electron . --pack=../../packs/demo-neko --autostart
```

实现要点：

- `main.js`：透明无边框窗口、`liushi://asset/<name>` 自定义协议（支持 pack 叠加与 CORS）、
  原生右键菜单、拖拽、位置/缩放持久化、开机自启（macOS LaunchAgent）、多开。
- `preload.js`：`contextIsolation` 下安全暴露 IPC API。
- `renderer.js`：移植 `Core` 状态机（index 解析、帧动画、点击/连击/肚子判定、字幕）、
  与 Go 后端通信（AI 对话、提醒、专注计时、事件轮询、TTS 播放）。

与 Java 版的差异：未实现首次启动皮肤选择器与「只看字幕」以外的全部边界细节，欢迎继续补齐。
