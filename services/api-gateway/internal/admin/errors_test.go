package admin

import (
	"context"
	"errors"
	"net/http/httptest"
	"strings"
	"testing"
)

type unavailableStore struct{}

func (unavailableStore) Update(context.Context, string, func(*State) error) error {
	return errors.New("store unavailable")
}

func TestAdministrativeErrors(t *testing.T) {
	store := &memory{data: map[string]*State{}}
	for _, tc := range []struct {
		name, method, path, body, media string
		store                           Store
		status                          int
	}{
		{"storage unavailable", "GET", "/v1/projects", "", "", unavailableStore{}, 503},
		{"storage absent", "GET", "/v1/projects", "", "", nil, 503},
		{"invalid route", "GET", "/bad", "", "", store, 404},
		{"invalid ID", "GET", "/v1/projects/bad", "", "", store, 404},
		{"unknown resource", "GET", "/v1/projects/" + strings.Repeat("a", 48), "", "", store, 404},
		{"wrong method", "PUT", "/v1/projects", "", "", store, 404},
		{"wrong content type", "POST", "/v1/projects", `{ "name": "P" }`, "text/plain", store, 415},
		{"oversized body", "POST", "/v1/projects", strings.Repeat("x", 16385), "application/json", store, 413},
		{"null input", "POST", "/v1/projects", `{"name":null}`, "application/json", store, 422},
		{"case mismatch", "POST", "/v1/projects", `{"Name":"P"}`, "application/json", store, 422},
		{"empty name", "POST", "/v1/projects", `{"name":""}`, "application/json", store, 422},
		{"invalid field", "POST", "/v1/projects", `{"name":"P","type":"backend"}`, "application/json", store, 422},
	} {
		t.Run(tc.name, func(t *testing.T) {
			r := httptest.NewRequest(tc.method, tc.path, strings.NewReader(tc.body))
			r.Header.Set("Authorization", "Bearer test-user")
			if tc.media != "" {
				r.Header.Set("Content-Type", tc.media)
			}
			w := httptest.NewRecorder()
			Handler(tc.store, verify{}).ServeHTTP(w, r)
			if w.Code != tc.status {
				t.Fatalf("received %d, expected %d", w.Code, tc.status)
			}
			if w.Header().Get("Content-Type") != "application/problem+json" || w.Header().Get("X-Request-ID") == "" {
				t.Fatal("error representation invalid")
			}
			if tc.status == 503 && w.Header().Get("Retry-After") == "" {
				t.Fatal("missing Retry-After")
			}
		})
	}
}
