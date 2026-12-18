# LiuShi-Pet 二次开发工程

对 [JokerAlger/LiuShi-Pet](https://github.com/JokerAlger/LiuShi-Pet) v1.6.6 的完整二次开发改造：
原仓库只有安装包，本工程从 `liu.jar` 反编译重建了可编译源码，并把资源全部解密为明文，
在此之上实现了换皮管线、Go 后端、交互增强和 Electron 技术栈移植。

> 原软件声明：永久免费，仅供个人非商业娱乐；转发/教程须注明作者（抖音 @Sovane）；禁止盈利或收费转卖。
> 软件作者：Sovane（抖音 42859116501）；形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。
> 详见 [NOTICE.md](NOTICE.md)。

## 功能总览

- **Java 桌宠客户端**（`src/main/java/liu/`）：原版全部玩法（动画状态机、语音、字幕、右键菜单）＋
  缩放、自由定位/记忆位置、锁定位置、窗口置顶、多实例（再来一只）、开机自启（macOS）、
  AI 对话、每日提醒、专注计时、TTS 语音播报。
- **Go 本地后端**（`backend/`）：OpenAI 兼容对话代理（未配 Key 时自动本地兜底）、
  提醒/专注计时调度、SSE 轮询事件流、macOS `say` TTS 合成，仅监听 `127.0.0.1`。
- **换皮/Mod 包**（`packs/`）：`--pack=目录` 叠加底座资源，只需放改动文件；
  附带原创程序绘制的 `packs/demo-neko` 小橘猫示例包（新立绘 + 新台词 + TTS 语音）。
- **Electron 移植**（`port/electron/`）：同一套 `assets/index` 与行为配置的跨平台桌面实现，
  透明无边框窗口、右键原生菜单、与 Go 后端互通。

## 快速开始

```sh
# 1) 启动 Go 后端（AI 对话 / 提醒 / 计时 / TTS；不配 Key 也能用兜底回复）
./start-backend.sh

# 2) 运行 Java 桌宠（开发模式，直接读明文 assets/）
./run-dev.sh --autostart

# 3) 运行换皮示例包（原创小橘猫）
./run-dev.sh --autostart --pack=packs/demo-neko

# 4) 校验资源 / 构建 / 打包
./verify.sh                # 校验 base 与加密 jar
./build.sh                 # 编译 Java + 加密打包 build/liu.jar + 构建 Go 后端
./package-macos.sh         # 生成自带运行时的 dist/macos/LiuShiPet.app

# 5) Electron 版
cd port/electron && npm install && npm start
npm run start:demo         # 使用示例换皮包启动

# 6) 重新生成示例换皮包
python3 tools/make_demo_pack.py packs/demo-neko
```

配置 AI：设置环境变量 `AI_API_KEY`、`AI_BASE_URL`（默认 OpenAI）、`AI_MODEL`、`AI_SYSTEM_PROMPT`，
或参考 `backend/config.example.json` 在项目根目录创建 `config.json`。

## 目录结构

```
assets/                4403 个明文资源（4350 PNG 帧 + 52 WAV + index）
src/main/java/liu/     Java 客户端源码（Core/Pet/Brand/Mod/Backend/Json/AutoStart）
backend/               Go 后端源码与测试（仅标准库）
packs/demo-neko/       原创小橘猫换皮示例包
port/electron/         Electron 技术栈移植
tools/                 构建工具：Crypto.java、make_demo_pack.py、LiuShi.icns
build.sh / run-dev.sh / verify.sh / package-macos.sh / start-backend.sh
MODDING.md             二次开发与 Mod 包指南
NOTICE.md              原项目署名与使用条款
```

## 文档

- [MODDING.md](MODDING.md)：资源格式、换皮、行为配置、Go 后端 API、Electron 说明
- [backend/README.md](backend/README.md)：后端接口与环境变量
- [port/electron/README.md](port/electron/README.md)：Electron 版说明
