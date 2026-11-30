package firebase

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"os"
	"sync"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/admin"
)

func TestReservationIntegration(t *testing.T) {
	if os.Getenv("GQR_FIREBASE_INTEGRATION") != "1" {
		t.Skip("opt-in integration")
	}
	ctx, cancel := context.WithTimeout(context.Background(), time.Minute)
	defer cancel()
	c, err := Open(ctx, os.Getenv("FIREBASE_PROJECT_ID"), os.Getenv("GOOGLE_APPLICATION_CREDENTIALS"))
	if err != nil {
		t.Fatal("Firebase initialization failed")
	}
	defer c.Close()
	var random [24]byte
	if _, err = rand.Read(random[:]); err != nil {
		t.Fatal("random unavailable")
	}
	id := hex.EncodeToString(random[:])
	owner := "gqr-test-" + id
	secret := "qr_sk_" + id
	root := c.DB.Collection("gateway_owners_v2").Doc(digest(owner))
	defer func() {
		cleanup, cancel := context.WithTimeout(context.Background(), 30*time.Second)
		defer cancel()
		if e := c.Update(cleanup, owner, func(s *admin.State) error {
			delete(s.Keys, id)
			delete(s.Applications, id)
			delete(s.Projects, id)
			delete(s.Usage, id)
			return nil
		}); e != nil {
			t.Error("test resource cleanup failed")
			return
		}
		if _, e := root.Delete(cleanup); e != nil {
			t.Error("test owner cleanup failed")
		}
	}()
	if err = c.Update(ctx, owner, func(s *admin.State) error {
		s.Init()
		s.Projects[id] = admin.Project{ID: id, Name: "gqr-test"}
		s.Applications[id] = admin.Application{ID: id, ProjectID: id, Name: "gqr-test", Type: "backend", Enabled: true, Permissions: []string{"generate"}}
		s.Keys[id] = admin.Key{ID: id, ApplicationID: id, Name: "gqr-test", Kind: "private", Hash: digest(secret)}
		u := admin.CurrentUsage(admin.Usage{}, time.Now())
		u.Used = u.Limit - 1
		s.Usage[id] = u
		return nil
	}); err != nil {
		t.Fatal("test resource creation failed")
	}
	var wg sync.WaitGroup
	results := make(chan int, 5)
	for i := 0; i < 5; i++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			status, _ := c.Reserve(ctx, secret, "generate", "", "", "", "")
			results <- status
		}()
	}
	wg.Wait()
	close(results)
	accepted := 0
	for status := range results {
		if status == 200 {
			accepted++
		} else if status != 429 {
			t.Errorf("unexpected response %d", status)
		}
	}
	if accepted != 1 {
		t.Fatalf("accepted %d", accepted)
	}
	if err = c.Update(ctx, owner, func(s *admin.State) error { k := s.Keys[id]; k.Revoked = true; s.Keys[id] = k; return nil }); err != nil {
		t.Fatal("revocation failed")
	}
	if status, _ := c.Reserve(ctx, secret, "generate", "", "", "", ""); status != 401 {
		t.Fatalf("revoked key returned %d", status)
	}
}
