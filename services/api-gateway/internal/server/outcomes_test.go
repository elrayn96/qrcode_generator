package server

import (
	"context"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
)

type receiptAuthorizer struct {
	status   int
	finished []bool
}

func (a *receiptAuthorizer) Reserve(context.Context, string, string, string, string, string, string) (int, time.Duration) {
	return a.status, time.Second
}

func (a *receiptAuthorizer) ReserveTracked(context.Context, string, string, string, string, string, string) (int, time.Duration, func(context.Context, bool) error) {
	if a.status != 200 {
		return a.status, time.Second, nil
	}
	return 200, 0, func(_ context.Context, success bool) error {
		a.finished = append(a.finished, success)
		return nil
	}
}

func TestTrackedAuthorizationOutcomes(t *testing.T) {
	engine := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusServiceUnavailable)
	}))
	defer engine.Close()
	for _, tc := range []struct {
		name, method, path, body string
		authorizerStatus, want   int
		finished, success        bool
	}{
		{"templates success", "GET", "/v1/templates", "", 200, 200, true, true},
		{"engine failure", "POST", "/v1/qr/generate", `{"type":"text","data":{"text":"test"}}`, 200, 503, true, false},
		{"invalid credential", "GET", "/v1/templates", "", 401, 401, false, false},
		{"forbidden", "GET", "/v1/templates", "", 403, 403, false, false},
		{"quota", "GET", "/v1/templates", "", 429, 429, false, false},
		{"unavailable", "GET", "/v1/templates", "", 503, 503, false, false},
	} {
		t.Run(tc.name, func(t *testing.T) {
			a := &receiptAuthorizer{status: tc.authorizerStatus}
			cfg := config.Config{QREngineURL: engine.URL, WorkerCount: 1, QueueCapacity: 1, RequestTimeout: time.Second}
			h, closeEngine := NewManaged(cfg, a)
			defer closeEngine()
			r := httptest.NewRequest(tc.method, tc.path, strings.NewReader(tc.body))
			r.Header.Set("X-API-Key", "qr_sk_"+strings.Repeat("a", 48))
			r.Header.Set("Content-Type", "application/json")
			w := httptest.NewRecorder()
			h.ServeHTTP(w, r)
			if w.Code != tc.want {
				t.Fatalf("status %d, expected %d", w.Code, tc.want)
			}
			if tc.finished {
				if len(a.finished) != 1 || a.finished[0] != tc.success {
					t.Fatal("outcome mismatch")
				}
			} else if len(a.finished) != 0 {
				t.Fatal("rejected request recorded outcome")
			}
			if (tc.want == 429 || tc.want == 503) && w.Header().Get("Retry-After") == "" {
				t.Fatal("missing Retry-After")
			}
		})
	}
}
