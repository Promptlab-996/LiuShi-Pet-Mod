package main

import (
	"sync"
	"time"
)

type Timer struct {
	ID      string `json:"id"`
	Label   string `json:"label"`
	Minutes int    `json:"minutes"`
	EndsAt  int64  `json:"endsAt"`
}

type TimerStore struct {
	mu     sync.Mutex
	timers map[string]*Timer
	bus    *EventBus
}

func NewTimerStore(bus *EventBus) *TimerStore {
	return &TimerStore{timers: map[string]*Timer{}, bus: bus}
}

func (s *TimerStore) Add(label string, minutes int) Timer {
	if minutes < 1 || minutes > 240 {
		minutes = 25
	}
	t := &Timer{ID: newID(), Label: label, Minutes: minutes, EndsAt: time.Now().Add(time.Duration(minutes) * time.Minute).Unix()}
	s.mu.Lock()
	s.timers[t.ID] = t
	s.mu.Unlock()
	go func() {
		time.Sleep(time.Until(time.Unix(t.EndsAt, 0)))
		s.mu.Lock()
		_, ok := s.timers[t.ID]
		delete(s.timers, t.ID)
		s.mu.Unlock()
		if ok {
			text := t.Label
			if text == "" {
				text = "计时结束"
			}
			s.bus.Emit("timer", text+"，时间到啦！", time.Now().Unix())
		}
	}()
	return *t
}

func (s *TimerStore) List() []Timer {
	s.mu.Lock()
	defer s.mu.Unlock()
	out := make([]Timer, 0, len(s.timers))
	for _, t := range s.timers {
		out = append(out, *t)
	}
	return out
}

func (s *TimerStore) Delete(id string) bool {
	s.mu.Lock()
	defer s.mu.Unlock()
	if _, ok := s.timers[id]; ok {
		delete(s.timers, id)
		return true
	}
	return false
}
