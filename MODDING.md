# LiuShi-Pet 二次开发工程

原仓库 [JokerAlger/LiuShi-Pet](https://github.com/JokerAlger/LiuShi-Pet) 只发布安装包，不含源码。
本工程从官方 v1.6.6 macOS/Linux 包内的 `liu.jar` 反编译重建，并把加密资源全部解密为明文，
可以直接改代码、改台词、换立绘、换语音，再打包回可运行的 `liu.jar` / macOS `.app`。

## 目录结构

```
assets/                 4403 个明文资源（4350 PNG 帧 + 52 WAV 语音 + index）
  index                 动画/台词总配置表（UTF-8，制表符分隔）
  s<style><动作>_<帧号>  PNG 256x366 RGBA 帧（文件名无扩展名，内容就是 PNG）
  v<行号>               WAV 16-bit 单声道 24000Hz 语音
src/main/java/liu/
  Core.java             状态机：轮播、点击判定、帧选择、字幕切换
  Pet.java              Swing 窗口、托盘菜单/右键菜单、音频播放、资源加载
  Brand.java            标题/版本/官网/署名/菜单分组等默认文案
  Mod.java              读取 mod.properties 覆盖值
  Secret.java           AES-256-GCM 资源容器密钥
tools/src/Crypto.java   资源加解密 / 打包工具
build.sh                编译 + 加密打包 -> build/liu.jar
run-dev.sh              用明文 assets/ 直接运行（改资源即时生效）
verify.sh               校验全部 4350 帧 + 52 语音（明文与加密两种模式）
package-macos.sh        生成自带运行时的 dist/macos/LiuShiPet.app
mod.properties.example  可选的 mod 配置模板
```

## 快速开始

```sh
./run-dev.sh --autostart   # 用明文 assets/ 启动桌宠（开发模式）
./run-dev.sh --verify      # 校验资源完整性
./build.sh                 # 编译并生成加密的 build/liu.jar
./verify.sh                # 同时校验开发模式与发布 jar
./package-macos.sh         # 生成免装 Java 的 LiuShiPet.app
```

开发模式通过 `--assets=assets`（或环境变量 `LIUSHI_ASSETS`）直接读取明文目录；
发布模式读取 jar 内 `/assets/*` 并用 `Secret.KEY` 做 AES-GCM 解密，两种模式互不影响。

## 资源格式

### index

每行一个动作，共 62 行，制表符分隔：

```
动作名  帧数  时长ms  是否有语音(0/1)  菜单与字幕标题  [到达毫秒:字幕]...
```

- 第 0 行 `rest`：待机；播放完后进入轮播队列（默认 rows 60,3,2,4,5,6,7）。
- 第 1 行 `entry`：启动动画。
- 第 10 行 `exit`：退出；播放完调用 `close()` 结束进程。
- 默认点击映射：
  - 点头：18% 概率播 `kang`（第 8 行），否则从第 28–59 行随机选一条短句。
  - 点肚子（y 207–314）：依次播放第 16/17/18 行。
  - 340ms 内连点 3 次以上：播放第 9 行 `laugh`。
- 语音行必须存在 `v<行号>` 文件，且第 4 列为 `1`。

### 帧文件

- 命名：`s<style><动作名>_<帧序号>`，从 0 开始。
- `style` 取 0–3：0 简洁原版 / 1 简洁石头眼镜 / 2 炕上原版 / 3 炕上石头眼镜。
- 有 9 个动作只有两套帧（entry/tea/oil/combo/eat1/eat6/eat7/kang/exit），
  style 2、3 会复用 s0、s1（代码里 `style &= 1`）。
- 尺寸必须是 256x366、RGBA PNG。帧播放速度固定 100ms/帧，行时长结束即切换动作。

### 语音

- 命名 `v<行号>`，WAV PCM 16-bit mono 24000Hz。可以换成任意同格式 WAV 或静音文件。

## 常见改编方式

### 1. 改台词/字幕（无需改 Java）

直接编辑 `assets/index`：

- 改字幕：修改每行 `毫秒:文本` 片段；文本越短显示越稳。
- 加短句：在末尾追加新行（例如第 62 行），帧素材按 `s<style><动作名>_N` 放置，然后：
  - 在 `mod.properties` 把 `tap.short.pool` 改成 `28-62`（或具体行号）。
  - 在 `mod.properties` 的 `menu.groups` 中把该行加入对应菜单分组。
- 改完整动作/新增长语音：追加行 + 放帧 + 放 `v<行号>`，并在 `mod.properties` 中配置点击/idle 映射。

> 注意：第 0/1/10 行承担待机、启动、退出语义，尽量不要移动它们的位置。

### 2. 换立绘/换皮肤

- 直接替换对应 `s*_<帧号>` 文件即可（保持 256x366 RGBA、帧数一致）。
- 4 个皮肤名称在 `mod.properties` 的 `skins.names`（逗号分隔）或 `Brand.DEFAULT_SKIN_NAMES` 修改。
- 想做更多动作或不同帧数，需要同步改 `index` 的帧数/时长与 `mod.properties` 映射。

### 3. 换语音

替换 `assets/v<行号>` 为同格式 WAV；只想看字就右键勾选「只看字幕」。

### 4. 行为/文案配置（不改代码）

复制 `mod.properties.example` 为 `assets/mod.properties`，按注释修改后 `./run-dev.sh` 即可生效；
发布时 `./build.sh` 会自动把它加密进 jar。

包含可配置项：标题/版本/官网/关于文案/署名链接/皮肤名/菜单分组/待机轮播序列/
点头短句池/点肚子序列/连击动作/上炕概率/配置存储节点名。

### 5. 改代码

- 界面与菜单：`src/main/java/liu/Pet.java`
- 点击与状态机：`src/main/java/liu/Core.java`
- 文案/默认值：`src/main/java/liu/Brand.java`
- 新增配置项：`src/main/java/liu/Mod.java` + 在调用处读取

改完执行 `./run-dev.sh` 试运行，`./verify.sh` 校验，`./build.sh` 生成发布 jar。

## 移动/缩放/多端说明

- 窗口固定 256x366、右下角定位、透明无边框；如需缩放/任意位置，修改 `Pet.ui()` 中的尺寸/定位与鼠标坐标判断。
- macOS 打包为自带运行时的 app-image；Windows/Linux 可直接用 Java 11+ 运行 `build/liu.jar`，
  如需原生安装包，用对应平台的 `jpackage` 以相同参数打包即可。

## 协议与署名

原软件声明：永久免费、仅供个人非商业娱乐、转发或制作教程须注明作者（抖音 @Sovane）、禁止盈利或收费转卖；
软件作者 Sovane（抖音 42859116501），形象来源 柳老丝（抖音 Lxf961112），权利归各自权利人。
二次开发与分发时请保留 `Brand.java` / `mod.properties` 中的原署名与上述声明。

## Mod 换皮包（推荐）

`--pack=<目录>` 会在底座资源之前查找同名文件，所以换皮包只需要放改动过的文件：

```
packs/demo-neko/
  index            新动画表（行号含义与底座一致）
  mod.properties   覆盖标题/皮肤名/菜单分组/点击池等
  s*...            PNG 帧（256x366 RGBA）
  v*               WAV 语音（可选）
```

```sh
./run-dev.sh --pack=packs/demo-neko --autostart
./run-dev.sh --pack=packs/demo-neko --verify
```

`packs/demo-neko` 是由 `tools/make_demo_pack.py` 生成的原创立绘示例（PIL 程序绘制 + macOS TTS 语音），
展示了最小的换皮包结构；可复制它改成自己的角色/台词/语音。

## 扩展功能配置

`mod.properties` 新增可选项：

```properties
backend.url=http://127.0.0.1:8765
tts.enabled=true
start.id=1
```

- **AI 对话**：右键「扩展功能 → AI 对话...」，请求发往 Go 后端 `/api/chat`；
  配置 `AI_API_KEY` 即可接入 OpenAI 兼容模型，不配置时返回内置兜底语录。
- **提醒 / 专注计时**：右键菜单添加，由 Go 后端调度，客户端每 2 秒轮询 `/api/events`，
  到点后气泡提示 + TTS 朗读（语音可关）。
- **缩放 / 定位 / 锁定 / 置顶 / 多开 / 开机自启**：右键「扩展功能」和主菜单项；
  位置、缩放、置顶、锁定按 profile 存于系统 Preferences。
- **多开**：`--profile=N` 使用独立偏好节点和初始偏移；菜单「再来一只」自动拉新进程。
- **开机自启**：macOS 下写入 `~/Library/LaunchAgents/<prefsNode>.plist`（下次登录生效），
  点击菜单勾选即可开启/关闭。

后端接口细节见 [backend/README.md](backend/README.md)；Electron 移植见 [port/electron/README.md](port/electron/README.md)。
