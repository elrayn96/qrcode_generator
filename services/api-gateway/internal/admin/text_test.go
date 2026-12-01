package admin

import (
	"encoding/json"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestProjectNameRemainsJSONText(t *testing.T) {
	store := &memory{data: map[string]*State{}}
	h := Handler(store, verify{})
	name := "<b>project name</b>"
	r := httptest.NewRequest("POST", "/v1/projects", strings.NewReader(`{"name":"`+name+`"}`))
	r.Header.Set("Authorization", "Bearer test-user")
	r.Header.Set("Content-Type", "application/json")
	w := httptest.NewRecorder()
	h.ServeHTTP(w, r)
	if w.Code != 201 || w.Header().Get("Content-Type") != "application/json" {
		t.Fatal("incorrect creation response")
	}
	if strings.Contains(w.Body.String(), "<b>") {
		t.Fatal("name not escaped in JSON")
	}
	var project Project
	if json.Unmarshal(w.Body.Bytes(), &project) != nil || project.Name != name {
		t.Fatal("name not preserved as text")
	}
}
