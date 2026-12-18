package main

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"strings"
	"sync/atomic"
	"time"
)

type ChatMessage struct {
	Role    string `json:"role"`
	Content string `json:"content"`
}

type ChatRequest struct {
	Message string        `json:"message"`
	History []ChatMessage `json:"history,omitempty"`
}

type ChatResponse struct {
	Reply  string `json:"reply"`
	Source string `json:"source"`
	Error  string `json:"error,omitempty"`
}

var fallbackReplies = []string{
	"俺在呢，有啥事慢慢说，船到桥头自然直。",
	"人生苦短，先把心情过好，其他的都不是事儿。",
	"事儿再大也能过去，别提前发愁嘛。",
	"喝口热茶歇一歇，想不明白的先放一放。",
	"你看狗儿红霞，日子是一天一天过出来的。",
}

var fallbackCounter atomic.Uint64

type ChatService struct {
	cfg    Config
	client *http.Client
}

func NewChatService(cfg Config) *ChatService {
	return &ChatService{cfg: cfg, client: &http.Client{Timeout: 40 * time.Second}}
}

func (s *ChatService) fallback(msg string) ChatResponse {
	n := fallbackCounter.Add(1)
	return ChatResponse{Reply: fallbackReplies[(n-1)%uint64(len(fallbackReplies))], Source: "fallback"}
}

func (s *ChatService) Reply(ctx context.Context, req ChatRequest) ChatResponse {
	msg := strings.TrimSpace(req.Message)
	if msg == "" {
		return ChatResponse{Reply: "咋不说话呀？", Source: "fallback"}
	}
	if len(msg) > 2000 {
		msg = msg[:2000]
	}
	if strings.TrimSpace(s.cfg.AIAPIKey) == "" {
		return s.fallback(msg)
	}

	messages := make([]ChatMessage, 0, len(req.History)+2)
	messages = append(messages, ChatMessage{Role: "system", Content: s.cfg.AISystem})
	if len(req.History) > 10 {
		req.History = req.History[len(req.History)-10:]
	}
	for _, m := range req.History {
		if (m.Role == "user" || m.Role == "assistant") && strings.TrimSpace(m.Content) != "" {
			messages = append(messages, m)
		}
	}
	messages = append(messages, ChatMessage{Role: "user", Content: msg})

	payload := map[string]any{
		"model":       s.cfg.AIModel,
		"messages":    messages,
		"temperature": 0.8,
		"max_tokens":  256,
	}
	body, _ := json.Marshal(payload)
	url := strings.TrimRight(s.cfg.AIBaseURL, "/") + "/chat/completions"
	httpReq, err := http.NewRequestWithContext(ctx, http.MethodPost, url, bytes.NewReader(body))
	if err != nil {
		resp := s.fallback(msg)
		resp.Error = err.Error()
		return resp
	}
	httpReq.Header.Set("Content-Type", "application/json")
	httpReq.Header.Set("Authorization", "Bearer "+s.cfg.AIAPIKey)

	resp, err := s.client.Do(httpReq)
	if err != nil {
		out := s.fallback(msg)
		out.Error = "upstream: " + err.Error()
		return out
	}
	defer resp.Body.Close()
	data, _ := io.ReadAll(io.LimitReader(resp.Body, 1<<20))
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		out := s.fallback(msg)
		out.Error = fmt.Sprintf("upstream status %d", resp.StatusCode)
		return out
	}
	var parsed struct {
		Choices []struct {
			Message ChatMessage `json:"message"`
		} `json:"choices"`
	}
	if err := json.Unmarshal(data, &parsed); err != nil || len(parsed.Choices) == 0 {
		out := s.fallback(msg)
		out.Error = "bad upstream response"
		return out
	}
	reply := strings.TrimSpace(parsed.Choices[0].Message.Content)
	if reply == "" {
		return s.fallback(msg)
	}
	return ChatResponse{Reply: reply, Source: "ai"}
}

var errNoTTS = errors.New("tts unsupported on this platform")
