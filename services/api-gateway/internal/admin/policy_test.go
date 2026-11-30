package admin

import (
	"crypto/sha256"
	"encoding/hex"
	"sync"
	"testing"
	"time"
)

func TestPolicy(t *testing.T) {
	secret := "qr_pk_" + id()
	hash := sha256.Sum256([]byte(secret))
	a := Application{ID: id(), Type: "web", Enabled: true, Permissions: []string{"generate"}, Restrictions: &Restrictions{Origins: []string{"https://example.com"}}}
	k := Key{ApplicationID: a.ID, Kind: "public", Hash: hex.EncodeToString(hash[:])}
	for _, c := range []struct {
		secret, permission, origin string
		allowed                    bool
	}{
		{secret, "generate", "https://example.com", true},
		{secret, "generate", "", false},
		{secret, "preview", "https://example.com", false},
		{secret + "x", "generate", "https://example.com", false},
	} {
		if Authorized(k, a, c.secret, c.permission, c.origin, "", "", "") != c.allowed {
			t.Fatal("unexpected decision")
		}
	}
	k.Revoked = true
	if Authorized(k, a, secret, "generate", "https://example.com", "", "", "") {
		t.Fatal("revoked key accepted")
	}
}

func TestUsagePeriod(t *testing.T) {
	now := time.Date(2026, 11, 30, 23, 59, 0, 0, time.UTC)
	u := CurrentUsage(Usage{}, now)
	u.Used = 99
	if CurrentUsage(u, now).Used != 99 {
		t.Fatal("premature reset")
	}
	if CurrentUsage(u, now.Add(time.Minute)).Used != 0 {
		t.Fatal("missing reset")
	}
}

func TestAdmission(t *testing.T) {
	now := time.Now()
	u := CurrentUsage(Usage{}, now)
	u.Used = u.Limit - 1
	var accepted bool
	u, _, accepted = Admit(u, now)
	if !accepted {
		t.Fatal("last quota rejected")
	}
	if _, retry, ok := Admit(u, now); ok || retry <= 0 {
		t.Fatal("quota exceeded")
	}
	u = CurrentUsage(Usage{}, now)
	u.Tokens = 0
	if _, _, ok := Admit(u, now); ok {
		t.Fatal("empty bucket admitted")
	}
	if _, _, ok := Admit(u, now.Add(time.Second)); !ok {
		t.Fatal("refill failed")
	}
}

func TestRestrictions(t *testing.T) {
	if ValidRestrictions("web", &Restrictions{Origins: []string{"https://*.example.com"}}) {
		t.Fatal("wildcard accepted")
	}
	if ValidRestrictions("backend", &Restrictions{IPs: []string{"not-ip"}}) {
		t.Fatal("invalid IP accepted")
	}
	if !ValidRestrictions("backend", &Restrictions{IPs: []string{"192.0.2.1"}}) {
		t.Fatal("valid IP rejected")
	}
}

func BenchmarkKeyPolicy(b *testing.B) {
	secret := "qr_sk_" + id()
	hash := sha256.Sum256([]byte(secret))
	a := Application{ID: id(), Type: "backend", Enabled: true, Permissions: []string{"generate"}}
	k := Key{ApplicationID: a.ID, Kind: "private", Hash: hex.EncodeToString(hash[:])}
	b.ReportAllocs()
	b.ResetTimer()
	for i := 0; i < b.N; i++ {
		if !Authorized(k, a, secret, "generate", "", "", "", "") {
			b.Fatal("unexpected rejection")
		}
	}
}

func BenchmarkReservationPolicy(b *testing.B) {
	now := time.Now()
	var mu sync.Mutex
	var usage Usage
	b.ReportAllocs()
	b.RunParallel(func(pb *testing.PB) {
		for pb.Next() {
			mu.Lock()
			if usage.Used >= 60 {
				usage = Usage{}
			}
			var ok bool
			usage, _, ok = Admit(usage, now)
			mu.Unlock()
			if !ok {
				b.Error("unexpected rejection")
			}
		}
	})
}

func TestConcurrentQuotaPolicy(t *testing.T) {
	now := time.Now()
	usage := CurrentUsage(Usage{}, now)
	usage.Used = usage.Limit - 1
	var mu sync.Mutex
	var wg sync.WaitGroup
	results := make(chan bool, 5)
	for i := 0; i < 5; i++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			mu.Lock()
			next, _, ok := Admit(usage, now)
			if ok {
				usage = next
			}
			mu.Unlock()
			results <- ok
		}()
	}
	wg.Wait()
	close(results)
	granted := 0
	for ok := range results {
		if ok {
			granted++
		}
	}
	if granted != 1 {
		t.Fatalf("granted %d", granted)
	}
}
