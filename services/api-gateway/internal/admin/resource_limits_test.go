package admin

import (
	"fmt"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestOwnerResourceLimits(t *testing.T) {
	const owner = "test-owner"
	state := &State{}
	state.Init()
	projectID := strings.Repeat("a", 48)
	appID := strings.Repeat("b", 48)
	state.Projects[projectID] = Project{ID: projectID, Name: "P"}
	state.Applications[appID] = Application{ID: appID, ProjectID: projectID, Name: "A", Type: "web", Enabled: true}
	store := &memory{data: map[string]*State{owner: state}}
	h := Handler(store, verify{})
	call := func(method, path, body string, want int) {
		t.Helper()
		r := httptest.NewRequest(method, path, strings.NewReader(body))
		r.Header.Set("Authorization", "Bearer "+owner)
		r.Header.Set("Content-Type", "application/json")
		w := httptest.NewRecorder()
		h.ServeHTTP(w, r)
		if w.Code != want {
			t.Fatalf("%s: got %d, expected %d", method, w.Code, want)
		}
	}
	appPath := "/v1/applications/" + appID
	projectPath := "/v1/projects/" + projectID
	call("POST", projectPath+"/applications", `{"name":"A","type":"unknown"}`, 422)
	call("PATCH", appPath, `{"permissions":["unknown"]}`, 422)
	call("PATCH", appPath, `{"name":"Updated","permissions":["preview"]}`, 200)
	call("POST", appPath+"/keys", `{"name":"public"}`, 201)
	for i := 0; len(state.Projects) < 100; i++ {
		key := fmt.Sprintf("%048x", i)
		state.Projects[key] = Project{ID: key, Name: "existing"}
	}
	call("POST", "/v1/projects", `{"name":"P"}`, 409)
	for i := 0; len(state.Applications) < 100; i++ {
		key := fmt.Sprintf("%048x", i)
		state.Applications[key] = Application{ID: key, ProjectID: projectID, Name: "existing", Type: "web"}
	}
	call("POST", projectPath+"/applications", `{"name":"A","type":"web"}`, 409)
	for i := 0; len(state.Keys) < 200; i++ {
		key := fmt.Sprintf("%048x", i)
		state.Keys[key] = Key{ID: key, ApplicationID: appID, Kind: "public"}
	}
	call("POST", appPath+"/keys", `{"name":"K"}`, 409)
}
