package main

import "sync"

type Event struct {
	ID   int64  `json:"id"`
	Type string `json:"type"`
	Text string `json:"text"`
	Ts   int64  `json:"ts"`
}

// EventBus is a small in-memory, monotonically numbered event ring.
// Clients poll /api/events?since=<lastId> to receive reminders and timer events.
type EventBus struct {
	mu     sync.Mutex
	next   int64
	events []Event
}

func NewEventBus() *EventBus {
	return &EventBus{next: 1}
}

func (b *EventBus) Emit(typ, text string, ts int64) Event {
	b.mu.Lock()
	defer b.mu.Unlock()
	ev := Event{ID: b.next, Type: typ, Text: text, Ts: ts}
	b.next++
	b.events = append(b.events, ev)
	if len(b.events) > 200 {
		b.events = b.events[len(b.events)-200:]
	}
	return ev
}

func (b *EventBus) Since(since int64) []Event {
	b.mu.Lock()
	defer b.mu.Unlock()
	out := make([]Event, 0, len(b.events))
	for _, ev := range b.events {
		if ev.ID > since {
			out = append(out, ev)
		}
	}
	return out
}
