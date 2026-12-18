# Go 后端（liushi-backend）

仅使用标准库，默认监听 `127.0.0.1:8765`。

## 启动

```sh
./build-backend.sh     # 编译到 build/liushi-backend 并运行 go test
./start-backend.sh     # 启动（自动构建）
```

## 环境变量 / config.json

| 变量 | 说明 | 默认 |
|---|---|---|
| `LIUSHI_ADDR` | 监听地址 | `127.0.0.1:8765` |
| `LIUSHI_DATA_DIR` | 提醒持久化目录 | `~/.liushi-pet` |
| `AI_BASE_URL` | OpenAI 兼容接口地址 | `https://api.openai.com/v1` |
| `AI_API_KEY` | API Key；为空时 /api/chat 返回本地兜底语录 | 空 |
| `AI_MODEL` | 模型名 | `gpt-4o-mini` |
| `AI_SYSTEM_PROMPT` | 人设提示词 | 内置桌宠人设 |
| `LIUSHI_TTS_VOICE` | macOS `say` 音色 | `Tingting` |

也可在项目根目录放置 `config.json`（字段见 `config.example.json`），环境变量优先级更高。

## API

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/health` | 健康检查与 AI 是否配置 |
| GET | `/api/config` | 脱敏配置 |
| POST | `/api/chat` | `{"message":"...","history":[{"role":"user","content":"..."}]}` → `{"reply":"...","source":"ai\|fallback"}` |
| POST | `/api/tts` | `{"text":"..."}` → `audio/wav`（macOS） |
| GET/POST | `/api/reminders` | 列表 / 新增 `{"time":"09:30","text":"喝水","repeat":"daily\|weekdays\|once"}` |
| DELETE | `/api/reminders/{id}` | 删除提醒 |
| GET/POST | `/api/timers` | 列表 / 新增 `{"minutes":25,"label":"专注"}` |
| DELETE | `/api/timers/{id}` | 取消计时 |
| GET | `/api/events?since=N` | 获取 ID > N 的事件（reminder / timer） |

提醒与计时触发后写入内存事件总线（最多保留 200 条），客户端每 2 秒轮询一次。
