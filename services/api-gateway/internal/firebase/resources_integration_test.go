package firebase

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/admin"
)

// This verifier isolates the storage integration from identity-provider setup.
// TestIDTokenIntegration independently exercises the real Firebase verifier.
type storageTestVerifier struct{}

func (storageTestVerifier) Verify(_ context.Context, token string) (string, error) {
	return token, nil
}

func TestScopedResourcesIntegration(t *testing.T) {
	if os.Getenv("GQR_FIREBASE_INTEGRATION") != "1" {
		t.Skip("opt-in Firestore integration")
	}
	ctx, cancel := context.WithTimeout(context.Background(), 3*time.Minute)
	defer cancel()
	c, err := Open(ctx, os.Getenv("FIREBASE_PROJECT_ID"), os.Getenv("GOOGLE_APPLICATION_CREDENTIALS"))
	if err != nil {
		t.Fatal("Firebase initialization failed")
	}
	defer c.Close()
	c.DailyQuota = 3
	var random [24]byte
	if _, err := rand.Read(random[:]); err != nil {
		t.Fatal("random unavailable")
	}
	owner := "gqr-test-" + hex.EncodeToString(random[:])
	// Only documents under the freshly generated test owner are ever cleaned up.
	defer func() {
		cleanup, cancel := context.WithTimeout(context.Background(), 60*time.Second)
		defer cancel()
		err := c.Update(cleanup, owner, func(s *admin.State) error {
			clear(s.Keys)
			clear(s.Applications)
			clear(s.Projects)
			clear(s.Usage)
			return nil
		})
		if err != nil {
			t.Error("test resource cleanup failed")
			return
		}
		if _, err := c.DB.Collection("gateway_owners_v2").Doc(digest(owner)).Delete(cleanup); err != nil {
			t.Error("test owner cleanup failed")
		}
	}()

	h := admin.HandlerWithQuota(c, storageTestVerifier{}, c.DailyQuota)
	call := func(method, path, body, uid string, want int, result any) {
		t.Helper()
		r := httptest.NewRequest(method, path, strings.NewReader(body)).WithContext(ctx)
		r.Header.Set("Authorization", "Bearer "+uid)
		if body != "" {
			r.Header.Set("Content-Type", "application/json")
		}
		w := httptest.NewRecorder()
		h.ServeHTTP(w, r)
		if w.Code != want {
			t.Fatalf("%s: got %d, expected %d", method, w.Code, want)
		}
		if w.Header().Get("X-Request-ID") == "" {
			t.Fatal("missing request ID")
		}
		if result != nil && json.Unmarshal(w.Body.Bytes(), result) != nil {
			t.Fatal("invalid response JSON")
		}
	}
	var project admin.Project
	call("POST", "/v1/projects", `{"name":"gqr-test"}`, owner, 201, &project)
	projectPath := "/v1/projects/" + project.ID
	call("GET", projectPath, "", owner, 200, nil)
	call("GET", projectPath, "", owner+"-other", 404, nil)
	call("PATCH", projectPath, `{"name":"gqr-test-updated"}`, owner, 200, nil)
	var projects []admin.Project
	call("GET", "/v1/projects", "", owner, 200, &projects)
	if len(projects) != 1 || projects[0].Name != "gqr-test-updated" {
		t.Fatal("project update not persisted")
	}

	var app admin.Application
	input := `{"name":"gqr-test","type":"backend","permissions":["generate"],"restrictions":{"ips":["192.0.2.10"]}}`
	call("POST", projectPath+"/applications", input, owner, 201, &app)
	appPath := "/v1/applications/" + app.ID
	call("GET", projectPath+"/applications", "", owner, 200, nil)
	call("GET", appPath, "", owner, 200, nil)
	call("DELETE", projectPath, "", owner, 409, nil)
	var created map[string]string
	call("POST", appPath+"/keys", `{"name":"gqr-test"}`, owner, 201, &created)
	secret := created["key"]
	if !strings.HasPrefix(secret, "qr_sk_") || created["id"] == "" {
		t.Fatal("invalid created key")
	}
	var keys []map[string]any
	call("GET", appPath+"/keys", "", owner, 200, &keys)
	if len(keys) != 1 || keys[0]["key"] != nil || keys[0]["hash"] != nil {
		t.Fatal("key listing leak or incorrect length")
	}

	reserve := func(permission, address string, want int, finish bool) {
		t.Helper()
		status, _, record := c.ReserveTracked(ctx, secret, permission, "", address, "", "")
		if status != want {
			t.Fatalf("reservation returned %d, expected %d", status, want)
		}
		if status == 200 {
			if record == nil || record(ctx, finish) != nil || record(ctx, !finish) != nil {
				t.Fatal("outcome was not recorded")
			}
		} else if record != nil {
			t.Fatal("rejected reservation has a receipt")
		}
	}
	reserve("preview", "192.0.2.10:1234", 403, false)
	reserve("generate", "192.0.2.11:1234", 403, false)
	reserve("generate", "192.0.2.10:1234", 200, true)
	reserve("generate", "192.0.2.10:1234", 200, false)
	var usage admin.Usage
	call("GET", appPath+"/usage", "", owner, 200, &usage)
	if usage.Used != 2 || usage.Limit != 3 {
		t.Fatal("quota mismatch")
	}
	scope := admin.Scope{Usage: admin.Selection{ID: app.ID}}
	if err := c.UpdateScoped(ctx, owner, scope, func(s *admin.State) error {
		actual := s.Usage[app.ID]
		if actual.Completed != 1 || actual.Failed != 1 {
			t.Error("incorrect outcome counts")
		}
		return nil
	}); err != nil {
		t.Fatal("usage lookup failed")
	}
	call("PATCH", appPath, `{"enabled":false}`, owner, 200, nil)
	reserve("generate", "192.0.2.10:1234", 403, false)
	call("PATCH", appPath, `{"enabled":true}`, owner, 200, nil)
	call("DELETE", "/v1/keys/"+created["id"], "", owner, 204, nil)
	reserve("generate", "192.0.2.10:1234", 401, false)
	call("DELETE", appPath, "", owner, 204, nil)
	reserve("generate", "192.0.2.10:1234", 401, false)
	call("DELETE", projectPath, "", owner, 204, nil)
	call("GET", projectPath, "", owner, 404, nil)

	closed, stop := context.WithCancel(ctx)
	stop()
	if status, _, _ := c.ReserveTracked(closed, secret, "generate", "", "", "", ""); status != 503 {
		t.Fatalf("cancelled persistence returned %d", status)
	}
}
