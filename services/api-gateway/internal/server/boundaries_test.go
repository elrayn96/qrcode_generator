package server

import (
	"context"
	"errors"
	"fmt"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
)

func TestRateLimiterBoundedMemory(t *testing.T) {
	now := time.Now()
	g := &gateway{counts: make(map[string]bucket)}
	for i := 0; i < 10000; i++ {
		g.counts[fmt.Sprintf("client-%d", i)] = bucket{60, now}
	}
	if g.allow("new-client") {
		t.Fatal("accepted new bucket while full")
	}
	g.counts["client-0"] = bucket{60, now.Add(-2 * time.Minute)}
	if !g.allow("new-client") || len(g.counts) != 10000 {
		t.Fatal("expired bucket not reclaimed")
	}
}

type failingBody struct{}

func (failingBody) Read([]byte) (int, error) { return 0, errors.New("body unavailable") }
func (failingBody) Close() error             { return nil }

func TestRenderReadFailureAndCancellation(t *testing.T) {
	g := &gateway{
		cfg:       config.Config{RequestTimeout: time.Second},
		counts:    make(map[string]bucket),
		admission: make(chan struct{}, 2),
		slots:     make(chan struct{}, 1),
	}
	r := httptest.NewRequest("POST", "/v1/qr/generate", nil)
	r.Header.Set("Content-Type", "application/json")
	r.Body = failingBody{}
	w := httptest.NewRecorder()
	g.render(w, r)
	if w.Code != 400 || len(g.admission) != 0 {
		t.Fatal("body read failure did not release admission")
	}
	g.slots <- struct{}{}
	ctx, cancel := context.WithCancel(context.Background())
	cancel()
	r = httptest.NewRequest("POST", "/v1/qr/generate", strings.NewReader(`{"type":"text","data":{"text":"test"}}`)).WithContext(ctx)
	r.Header.Set("Content-Type", "application/json")
	w = httptest.NewRecorder()
	g.render(w, r)
	if w.Code != 504 || len(g.admission) != 0 {
		t.Fatal("cancelled wait did not release admission")
	}
}
