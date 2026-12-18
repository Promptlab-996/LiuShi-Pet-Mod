package main

import (
	"context"
	"errors"
	"flag"
	"log"
	"net/http"
	"os"
	"os/signal"
	"strconv"
	"strings"
	"syscall"
	"time"
)

func main() {
	cfg := loadConfig()
	addr := flag.String("addr", cfg.Addr, "listen address (loopback recommended)")
	flag.Parse()

	bus := NewEventBus()
	reminders := NewReminderStore(cfg.DataDir, bus)
	timers := NewTimerStore(bus)
	chat := NewChatService(cfg)
	tts := NewTTSService(cfg.TTSVoice)

	stop := make(chan struct{})
	reminders.StartScheduler(stop)

	mux := http.NewServeMux()
	mux.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		writeJSON(w, http.StatusOK, map[string]any{
			"ok":           true,
			"version":      cfg.Version,
			"aiConfigured": strings.TrimSpace(cfg.AIAPIKey) != "",
			"go":           "1.22+",
		})
	})
	mux.HandleFunc("/api/config", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		writeJSON(w, http.StatusOK, map[string]any{
			"aiConfigured": strings.TrimSpace(cfg.AIAPIKey) != "",
			"model":        cfg.AIModel,
			"baseURL":      cfg.AIBaseURL,
			"ttsVoice":     cfg.TTSVoice,
		})
	})
	mux.HandleFunc("/api/chat", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		if r.Method == http.MethodOptions {
			return
		}
		if r.Method != http.MethodPost {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		var req ChatRequest
		if err := decodeJSON(r, &req); err != nil {
			http.Error(w, "bad json", http.StatusBadRequest)
			return
		}
		ctx, cancel := context.WithTimeout(r.Context(), 45*time.Second)
		defer cancel()
		writeJSON(w, http.StatusOK, chat.Reply(ctx, req))
	})
	mux.HandleFunc("/api/tts", tts.Handler)
	mux.HandleFunc("/api/reminders", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		if r.Method == http.MethodOptions {
			return
		}
		switch r.Method {
		case http.MethodGet:
			writeJSON(w, http.StatusOK, map[string]any{"reminders": reminders.List()})
		case http.MethodPost:
			var rem Reminder
			if err := decodeJSON(r, &rem); err != nil {
				http.Error(w, "bad json", http.StatusBadRequest)
				return
			}
			created, err := reminders.Add(rem)
			if err != nil {
				http.Error(w, err.Error(), http.StatusBadRequest)
				return
			}
			writeJSON(w, http.StatusCreated, created)
		default:
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		}
	})
	mux.HandleFunc("/api/reminders/", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		if r.Method == http.MethodOptions {
			return
		}
		if r.Method != http.MethodDelete {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		id := strings.TrimPrefix(r.URL.Path, "/api/reminders/")
		if reminders.Delete(id) {
			writeJSON(w, http.StatusOK, map[string]any{"ok": true})
		} else {
			http.NotFound(w, r)
		}
	})
	mux.HandleFunc("/api/timers", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		if r.Method == http.MethodOptions {
			return
		}
		switch r.Method {
		case http.MethodGet:
			writeJSON(w, http.StatusOK, map[string]any{"timers": timers.List()})
		case http.MethodPost:
			var body struct {
				Minutes int    `json:"minutes"`
				Label   string `json:"label"`
			}
			if err := decodeJSON(r, &body); err != nil {
				http.Error(w, "bad json", http.StatusBadRequest)
				return
			}
			t := timers.Add(body.Label, body.Minutes)
			writeJSON(w, http.StatusCreated, t)
		default:
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		}
	})
	mux.HandleFunc("/api/timers/", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		if r.Method == http.MethodOptions {
			return
		}
		if r.Method != http.MethodDelete {
			http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
			return
		}
		id := strings.TrimPrefix(r.URL.Path, "/api/timers/")
		if timers.Delete(id) {
			writeJSON(w, http.StatusOK, map[string]any{"ok": true})
		} else {
			http.NotFound(w, r)
		}
	})
	mux.HandleFunc("/api/events", func(w http.ResponseWriter, r *http.Request) {
		cors(w)
		since, _ := strconv.ParseInt(r.URL.Query().Get("since"), 10, 64)
		events := bus.Since(since)
		var last int64 = since
		if len(events) > 0 {
			last = events[len(events)-1].ID
		}
		writeJSON(w, http.StatusOK, map[string]any{"events": events, "last": last})
	})

	server := &http.Server{Addr: *addr, Handler: recoverMW(mux), ReadHeaderTimeout: 5 * time.Second}
	go func() {
		log.Printf("liushi-backend %s listening on http://%s (data: %s, ai: %v)", cfg.Version, *addr, cfg.DataDir, cfg.AIAPIKey != "")
		if err := server.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			log.Fatal(err)
		}
	}()

	sig := make(chan os.Signal, 1)
	signal.Notify(sig, syscall.SIGINT, syscall.SIGTERM)
	<-sig
	close(stop)
	ctx, cancel := context.WithTimeout(context.Background(), 3*time.Second)
	defer cancel()
	_ = server.Shutdown(ctx)
}

func recoverMW(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if !localOnly(r) {
			http.Error(w, "forbidden host", http.StatusForbidden)
			return
		}
		defer func() {
			if v := recover(); v != nil {
				log.Printf("panic: %v", v)
				http.Error(w, "internal error", http.StatusInternalServerError)
			}
		}()
		next.ServeHTTP(w, r)
	})
}
