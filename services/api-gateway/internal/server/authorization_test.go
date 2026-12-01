package server

import (
	"context"
	"net/http"
	"net/http/httptest"
	"strings"
	"sync/atomic"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
)

type testAuthorizer struct {
	calls  atomic.Int32
	status atomic.Int32
}

func (a *testAuthorizer) Reserve(_ context.Context, _, _, _, _, _, _ string) (int, time.Duration) {
	a.calls.Add(1)
	return int(a.status.Load()), time.Second
}

func TestPublicAuthorization(t *testing.T) {
	a := &testAuthorizer{}
	a.status.Store(200)
	g := NewAuthorized(config.Config{WorkerCount: 1, QueueCapacity: 1, RequestTimeout: time.Second}, a)
	key := "qr_sk_" + strings.Repeat("a", 48)
	for _, c := range []struct {
		path, body, key string
		status          int
		calls           int32
	}{
		{"/v1/templates", "", "bad", 401, 0},
		{"/v1/qr/generate", "{}", key, 422, 0},
		{"/v1/templates", "", key, 200, 1},
	} {
		method := "GET"
		if c.body != "" {
			method = "POST"
		}
		r := httptest.NewRequest(method, c.path, strings.NewReader(c.body))
		r.Header.Set("Content-Type", "application/json")
		r.Header.Set("X-API-Key", c.key)
		w := httptest.NewRecorder()
		g.ServeHTTP(w, r)
		if w.Code != c.status || a.calls.Load() != c.calls {
			t.Fatalf("status=%d calls=%d", w.Code, a.calls.Load())
		}
	}
	a.status.Store(401)
	r := httptest.NewRequest("GET", "/v1/templates", nil)
	r.Header.Set("X-API-Key", key)
	w := httptest.NewRecorder()
	g.ServeHTTP(w, r)
	if w.Code != 401 {
		t.Fatal("invalid credential fell back")
	}
}

func TestQueueRejectsBeforeReserve(t *testing.T) {
	started := make(chan struct{})
	release := make(chan struct{})
	done := make(chan struct{})
	engine := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		close(started)
		<-release
		w.Header().Set("Content-Type", "image/png")
		w.Write([]byte("test"))
	}))
	defer engine.Close()
	a := &testAuthorizer{}
	a.status.Store(200)
	g := NewAuthorized(config.Config{WorkerCount: 1, QueueCapacity: 0, RequestTimeout: 5 * time.Second, QREngineURL: engine.URL}, a)
	request := func() *http.Request {
		r := httptest.NewRequest("POST", "/v1/qr/generate", strings.NewReader(`{"type":"text","data":{"text":"example"}}`))
		r.Header.Set("Content-Type", "application/json")
		r.Header.Set("X-API-Key", "qr_sk_"+strings.Repeat("a", 48))
		return r
	}
	go func() { defer close(done); g.ServeHTTP(httptest.NewRecorder(), request()) }()
	select {
	case <-started:
	case <-time.After(2 * time.Second):
		close(release)
		<-done
		t.Fatal("engine did not start")
	}
	w := httptest.NewRecorder()
	g.ServeHTTP(w, request())
	close(release)
	<-done
	if w.Code != 503 || a.calls.Load() != 1 {
		t.Fatalf("status=%d reservations=%d", w.Code, a.calls.Load())
	}
}
