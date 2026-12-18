package main

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
	"time"
)

func TestChatFallback(t *testing.T) {
	svc := NewChatService(Config{})
	resp := svc.Reply(context.Background(), ChatRequest{Message: "你好"})
	if resp.Source != "fallback" || resp.Reply == "" {
		t.Fatalf("unexpected fallback: %+v", resp)
	}
}

func TestChatUpstream(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/v1/chat/completions" {
			t.Errorf("unexpected path %s", r.URL.Path)
		}
		if r.Header.Get("Authorization") != "Bearer test-key" {
			t.Errorf("missing auth")
		}
		http.ServeFile(w, r, "/dev/null") // replaced below
	}))
	defer srv.Close()
	srv.Config.Handler = http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_ = json.NewEncoder(w).Encode(map[string]any{
			"choices": []map[string]any{{"message": map[string]string{"role": "assistant", "content": "好的"}}},
		})
	})
	svc := NewChatService(Config{AIBaseURL: srv.URL + "/v1", AIAPIKey: "test-key", AIModel: "m", AISystem: "s"})
	resp := svc.Reply(context.Background(), ChatRequest{Message: "hi"})
	if resp.Reply != "好的" || resp.Source != "ai" {
		t.Fatalf("unexpected reply: %+v", resp)
	}
}

func TestReminderValidationAndFire(t *testing.T) {
	dir := t.TempDir()
	bus := NewEventBus()
	store := NewReminderStore(dir, bus)
	if _, err := store.Add(Reminder{Time: "25:99", Text: "x"}); err == nil {
		t.Fatal("expected invalid time error")
	}
	r, err := store.Add(Reminder{Time: "09:30", Text: "喝水", Repeat: "daily"})
	if err != nil {
		t.Fatal(err)
	}
	now := time.Date(2026, 12, 18, 9, 30, 0, 0, time.Local)
	store.tick(now)
	events := bus.Since(0)
	if len(events) != 1 || events[0].Text != "喝水" || events[0].Type != "reminder" {
		t.Fatalf("unexpected events: %+v", events)
	}
	// Same minute should not fire twice.
	store.tick(now.Add(30 * time.Second))
	if len(bus.Since(0)) != 1 {
		t.Fatal("reminder fired twice")
	}
	// Delete works.
	if !store.Delete(r.ID) {
		t.Fatal("delete failed")
	}
}

func TestEventsSince(t *testing.T) {
	bus := NewEventBus()
	bus.Emit("timer", "a", 1)
	bus.Emit("timer", "b", 2)
	ev := bus.Since(1)
	if len(ev) != 1 || ev[0].Text != "b" {
		t.Fatalf("unexpected: %+v", ev)
	}
}

func TestTimerStore(t *testing.T) {
	bus := NewEventBus()
	ts := NewTimerStore(bus)
	timer := ts.Add("专注", 1)
	if timer.ID == "" || len(ts.List()) != 1 {
		t.Fatal("timer not created")
	}
	if !ts.Delete(timer.ID) || len(ts.List()) != 0 {
		t.Fatal("timer not deleted")
	}
}
