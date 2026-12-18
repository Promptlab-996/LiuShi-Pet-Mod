package main

import (
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"errors"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"time"
)

type Reminder struct {
	ID        string `json:"id"`
	Time      string `json:"time"`
	Text      string `json:"text"`
	Repeat    string `json:"repeat"`
	Enabled   bool   `json:"enabled"`
	LastFired string `json:"lastFired,omitempty"`
	CreatedAt int64  `json:"createdAt"`
}

type ReminderStore struct {
	mu   sync.Mutex
	path string
	file []Reminder
	bus  *EventBus
}

func NewReminderStore(dataDir string, bus *EventBus) *ReminderStore {
	s := &ReminderStore{path: filepath.Join(dataDir, "reminders.json"), bus: bus}
	_ = os.MkdirAll(dataDir, 0o755)
	if data, err := os.ReadFile(s.path); err == nil {
		_ = json.Unmarshal(data, &s.file)
	}
	return s
}

func (s *ReminderStore) saveLocked() {
	data, _ := json.MarshalIndent(s.file, "", "  ")
	_ = os.WriteFile(s.path, data, 0o600)
}

func (s *ReminderStore) List() []Reminder {
	s.mu.Lock()
	defer s.mu.Unlock()
	out := make([]Reminder, len(s.file))
	copy(out, s.file)
	return out
}

func validateReminder(r *Reminder) error {
	r.Time = strings.TrimSpace(r.Time)
	r.Text = strings.TrimSpace(r.Text)
	r.Repeat = strings.ToLower(strings.TrimSpace(r.Repeat))
	if _, err := time.Parse("15:04", r.Time); err != nil {
		return errors.New("time must be HH:MM")
	}
	if r.Text == "" || len(r.Text) > 200 {
		return errors.New("text must be 1-200 chars")
	}
	if r.Repeat == "" {
		r.Repeat = "daily"
	}
	if r.Repeat != "daily" && r.Repeat != "weekdays" && r.Repeat != "once" {
		return errors.New("repeat must be daily, weekdays or once")
	}
	return nil
}

func newID() string {
	b := make([]byte, 6)
	_, _ = rand.Read(b)
	return hex.EncodeToString(b)
}

func (s *ReminderStore) Add(r Reminder) (Reminder, error) {
	if err := validateReminder(&r); err != nil {
		return Reminder{}, err
	}
	r.ID = newID()
	r.Enabled = true
	r.CreatedAt = time.Now().Unix()
	s.mu.Lock()
	defer s.mu.Unlock()
	s.file = append(s.file, r)
	s.saveLocked()
	return r, nil
}

func (s *ReminderStore) Delete(id string) bool {
	s.mu.Lock()
	defer s.mu.Unlock()
	for i := range s.file {
		if s.file[i].ID == id {
			s.file = append(s.file[:i], s.file[i+1:]...)
			s.saveLocked()
			return true
		}
	}
	return false
}

func shouldFire(r Reminder, now time.Time) bool {
	if !r.Enabled {
		return false
	}
	if now.Format("15:04") != r.Time {
		return false
	}
	today := now.Format("2006-01-02")
	if r.LastFired == today {
		return false
	}
	switch r.Repeat {
	case "weekdays":
		wd := now.Weekday()
		return wd != time.Saturday && wd != time.Sunday
	case "once", "daily":
		return true
	}
	return false
}

// StartScheduler checks reminders every two seconds in a background goroutine.
func (s *ReminderStore) StartScheduler(stop <-chan struct{}) {
	go func() {
		ticker := time.NewTicker(2 * time.Second)
		defer ticker.Stop()
		for {
			select {
			case <-stop:
				return
			case now := <-ticker.C:
				s.tick(now)
			}
		}
	}()
}

func (s *ReminderStore) tick(now time.Time) {
	s.mu.Lock()
	defer s.mu.Unlock()
	changed := false
	today := now.Format("2006-01-02")
	kept := s.file[:0]
	for _, r := range s.file {
		if shouldFire(r, now) {
			r.LastFired = today
			s.bus.Emit("reminder", r.Text, now.Unix())
			if r.Repeat == "once" {
				r.Enabled = false
			}
			changed = true
		}
		if r.Enabled {
			kept = append(kept, r)
		}
	}
	if changed {
		s.file = kept
		s.saveLocked()
	}
}
