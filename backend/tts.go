package main

import (
	"bytes"
	"errors"
	"net/http"
	"os"
	"os/exec"
	"runtime"
	"strings"
	"sync"
)

type TTSService struct {
	voice string
	mu    sync.Mutex
	cache map[string][]byte
	order []string
}

func NewTTSService(voice string) *TTSService {
	return &TTSService{voice: voice, cache: map[string][]byte{}}
}

func (s *TTSService) Synthesize(text string) ([]byte, error) {
	text = strings.TrimSpace(text)
	if text == "" {
		return nil, errors.New("empty text")
	}
	if len([]rune(text)) > 300 {
		text = string([]rune(text)[:300])
	}
	if runtime.GOOS != "darwin" {
		return nil, errNoTTS
	}
	s.mu.Lock()
	if wav, ok := s.cache[text]; ok {
		s.mu.Unlock()
		return wav, nil
	}
	s.mu.Unlock()

	dir, err := os.MkdirTemp("", "liushi-tts-*")
	if err != nil {
		return nil, err
	}
	defer os.RemoveAll(dir)
	aiff := dir + "/speech.aiff"
	wav := dir + "/speech.wav"

	say := exec.Command("say", "-v", s.voice, "-o", aiff, text)
	if out, err := say.CombinedOutput(); err != nil {
		return nil, errors.New("say failed: " + string(out))
	}
	conv := exec.Command("afconvert", "-f", "WAVE", "-d", "LEI16@24000", "-c", "1", aiff, wav)
	if out, err := conv.CombinedOutput(); err != nil {
		return nil, errors.New("afconvert failed: " + string(out))
	}
	data, err := os.ReadFile(wav)
	if err != nil {
		return nil, err
	}

	s.mu.Lock()
	if len(s.order) >= 64 {
		delete(s.cache, s.order[0])
		s.order = s.order[1:]
	}
	s.cache[text] = data
	s.order = append(s.order, text)
	s.mu.Unlock()
	return data, nil
}

func (s *TTSService) Handler(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodPost {
		http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		return
	}
	var body struct {
		Text string `json:"text"`
	}
	if err := decodeJSON(r, &body); err != nil {
		http.Error(w, "bad json", http.StatusBadRequest)
		return
	}
	wav, err := s.Synthesize(body.Text)
	if err != nil {
		if errors.Is(err, errNoTTS) {
			http.Error(w, err.Error(), http.StatusNotImplemented)
			return
		}
		http.Error(w, err.Error(), http.StatusInternalServerError)
		return
	}
	w.Header().Set("Content-Type", "audio/wav")
	_, _ = ioCopy(bytes.NewReader(wav), w)
}
