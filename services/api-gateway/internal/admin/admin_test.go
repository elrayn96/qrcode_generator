package admin

import (
	"context"
	"encoding/json"
	"net/http/httptest"
	"strings"
	"sync"
	"testing"
)

type memory struct {
	mu   sync.Mutex
	data map[string]*State
}

func (m *memory) Update(_ context.Context, u string, f func(*State) error) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.data[u] == nil {
		m.data[u] = &State{}
	}
	return f(m.data[u])
}

type verify struct{}

func (verify) Verify(_ context.Context, t string) (string, error) { return t, nil }
func TestAdmin(t *testing.T) {
	m := &memory{data: map[string]*State{}}
	h := Handler(m, verify{})
	call := func(method, path, body, user string, want int) *httptest.ResponseRecorder {
		r := httptest.NewRequest(method, path, strings.NewReader(body))
		if body != "" {
			r.Header.Set("Content-Type", "application/json")
		}
		if user != "" {
			r.Header.Set("Authorization", "Bearer "+user)
		}
		w := httptest.NewRecorder()
		h.ServeHTTP(w, r)
		if w.Code != want {
			t.Fatalf("%s: %d != %d", method, w.Code, want)
		}
		return w
	}
	call("GET", "/v1/projects", "", "", 401)
	w := call("POST", "/v1/projects", `{"name":"P"}`, "alice", 201)
	var p Project
	json.Unmarshal(w.Body.Bytes(), &p)
	path := "/v1/projects/" + p.ID
	call("GET", "/v1/projects", "", "alice", 200)
	call("GET", path, "", "alice", 200)
	call("POST", "/v1/projects", `{"name":"P","unexpected":true}`, "alice", 422)
	call("POST", "/v1/projects", `{"name":"P","name":"Q"}`, "alice", 422)
	call("POST", "/v1/projects", `{"name":"P"}`, "qr_pk_test", 401)
	call("GET", path, "", "bob", 404)
	call("PATCH", path, `{"name":"P2"}`, "alice", 200)
	w = call("POST", path+"/applications", `{"name":"A","type":"backend","permissions":["generate"]}`, "alice", 201)
	var a Application
	json.Unmarshal(w.Body.Bytes(), &a)
	ap := "/v1/applications/" + a.ID
	call("GET", path+"/applications", "", "alice", 200)
	call("GET", ap, "", "alice", 200)
	call("PATCH", ap, `{"enabled":false}`, "alice", 200)
	call("PATCH", ap, `{"enabled":true}`, "alice", 200)
	call("GET", ap+"/usage", "", "alice", 200)
	call("PATCH", ap, `{"name":""}`, "alice", 422)
	call("PATCH", ap, `{"restrictions":{"origins":["https://example.com"]}}`, "alice", 422)
	call("PATCH", ap, `{"restrictions":{"ips":["192.0.2.1"]}}`, "alice", 200)
	w = call("POST", ap+"/keys", `{"name":"K"}`, "alice", 201)
	var k map[string]string
	json.Unmarshal(w.Body.Bytes(), &k)
	if !strings.HasPrefix(k["key"], "qr_sk_") {
		t.Fatal("incorrect key kind")
	}
	w = call("GET", ap+"/keys", "", "alice", 200)
	if strings.Contains(w.Body.String(), k["key"]) {
		t.Fatal("secret leaked")
	}
	call("DELETE", "/v1/keys/"+k["id"], "", "bob", 404)
	call("DELETE", "/v1/keys/"+k["id"], "", "alice", 204)
	call("DELETE", path, "", "alice", 409)
	call("DELETE", ap, "", "alice", 204)
	call("DELETE", path, "", "alice", 204)
}
