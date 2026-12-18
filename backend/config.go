package main

import (
	"encoding/json"
	"os"
	"path/filepath"
	"strings"
)

// Config holds runtime settings. Environment variables override config.json,
// which is loaded from LIUSHI_CONFIG or ./config.json when present.
type Config struct {
	Addr      string `json:"addr"`
	DataDir   string `json:"dataDir"`
	AIBaseURL string `json:"aiBaseURL"`
	AIAPIKey  string `json:"aiAPIKey"`
	AIModel   string `json:"aiModel"`
	AISystem  string `json:"aiSystemPrompt"`
	TTSVoice  string `json:"ttsVoice"`
	Version   string `json:"-"`
}

func defaultConfig() Config {
	home, _ := os.UserHomeDir()
	return Config{
		Addr:      "127.0.0.1:8765",
		DataDir:   filepath.Join(home, ".liushi-pet"),
		AIBaseURL: "https://api.openai.com/v1",
		AIAPIKey:  "",
		AIModel:   "gpt-4o-mini",
		AISystem:  "你是桌面宠物柳师，性格豁达幽默，说话简短接地气，偶尔用西北方言，回答不超过60字，不要说教。",
		TTSVoice:  "Tingting",
		Version:   "1.0.0",
	}
}

func loadConfig() Config {
	cfg := defaultConfig()
	path := os.Getenv("LIUSHI_CONFIG")
	if path == "" {
		path = "config.json"
	}
	if data, err := os.ReadFile(path); err == nil {
		_ = json.Unmarshal(data, &cfg)
	}
	env := func(key string, dst *string) {
		if v := strings.TrimSpace(os.Getenv(key)); v != "" {
			*dst = v
		}
	}
	env("LIUSHI_ADDR", &cfg.Addr)
	env("LIUSHI_DATA_DIR", &cfg.DataDir)
	env("AI_BASE_URL", &cfg.AIBaseURL)
	env("AI_API_KEY", &cfg.AIAPIKey)
	env("AI_MODEL", &cfg.AIModel)
	env("AI_SYSTEM_PROMPT", &cfg.AISystem)
	env("LIUSHI_TTS_VOICE", &cfg.TTSVoice)
	return cfg
}
