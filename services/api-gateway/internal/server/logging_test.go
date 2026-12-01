package server

import (
	"bytes"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
)

func TestRenderLogsExcludeContentAndCredentials(t *testing.T) {
	var logs bytes.Buffer
	previous := slog.Default()
	slog.SetDefault(slog.New(slog.NewJSONHandler(&logs, nil)))
	t.Cleanup(func() { slog.SetDefault(previous) })
	engine := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.Header().Set("Content-Type", "image/png")
		w.Write([]byte("synthetic-render"))
	}))
	defer engine.Close()
	a := &testAuthorizer{}
	a.status.Store(200)
	cfg := config.Config{QREngineURL: engine.URL, WorkerCount: 1, QueueCapacity: 1, RequestTimeout: time.Second}
	h, closeEngine := NewManaged(cfg, a)
	defer closeEngine()
	key := "qr_sk_" + strings.Repeat("a", 48)
	content := "synthetic-private-qr-content"
	r := httptest.NewRequest("POST", "/v1/qr/generate", strings.NewReader(`{"type":"text","data":{"text":"`+content+`"}}`))
	r.Header.Set("Content-Type", "application/json")
	r.Header.Set("X-API-Key", key)
	w := httptest.NewRecorder()
	h.ServeHTTP(w, r)
	if w.Code != 200 {
		t.Fatalf("render status %d", w.Code)
	}
	output := logs.String()
	if strings.Contains(output, key) || strings.Contains(output, content) || strings.Contains(output, "synthetic-render") {
		t.Fatal("render log disclosed sensitive data")
	}
	if !strings.Contains(output, w.Header().Get("X-Request-ID")) || !strings.Contains(output, "duration_ms") {
		t.Fatal("missing correlation or duration")
	}
}
