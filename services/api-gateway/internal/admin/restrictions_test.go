package admin

import (
	"crypto/sha256"
	"encoding/hex"
	"strings"
	"testing"
	"time"
)

func TestClientRestrictions(t *testing.T) {
	for _, tc := range []struct {
		name, kind, origin, address, pkg, fingerprint string
		r                                             *Restrictions
		want                                          bool
	}{
		{name: "web allowed", kind: "web", origin: "https://example.com", r: &Restrictions{Origins: []string{"https://example.com"}}, want: true},
		{name: "web origin absent", kind: "web", r: &Restrictions{Origins: []string{"https://example.com"}}},
		{name: "web restriction missing", kind: "web", origin: "https://example.com"},
		{name: "android allowed", kind: "android", pkg: "com.example.app", fingerprint: "ABCD", r: &Restrictions{PackageName: "com.example.app", CertificateFingerprint: "ABCD"}, want: true},
		{name: "android package mismatch", kind: "android", pkg: "com.example.other", fingerprint: "ABCD", r: &Restrictions{PackageName: "com.example.app", CertificateFingerprint: "ABCD"}},
		{name: "android fingerprint mismatch", kind: "android", pkg: "com.example.app", fingerprint: "OTHER", r: &Restrictions{PackageName: "com.example.app", CertificateFingerprint: "ABCD"}},
		{name: "backend unrestricted", kind: "backend", want: true},
		{name: "backend empty restrictions", kind: "backend", r: &Restrictions{}, want: true},
		{name: "backend IPv4", kind: "backend", address: "192.0.2.1:123", r: &Restrictions{IPs: []string{"192.0.2.1"}}, want: true},
		{name: "backend IPv6", kind: "backend", address: "[2001:db8::1]:123", r: &Restrictions{IPs: []string{"2001:db8::1"}}, want: true},
		{name: "backend denied", kind: "backend", address: "192.0.2.2:123", r: &Restrictions{IPs: []string{"192.0.2.1"}}},
		{name: "backend missing port", kind: "backend", address: "192.0.2.1", r: &Restrictions{IPs: []string{"192.0.2.1"}}},
	} {
		t.Run(tc.name, func(t *testing.T) {
			kind, prefix := "public", "qr_pk_"
			if tc.kind == "backend" {
				kind, prefix = "private", "qr_sk_"
			}
			secret := prefix + strings.Repeat("a", 48)
			hash := sha256.Sum256([]byte(secret))
			app := Application{ID: "app", Type: tc.kind, Enabled: true, Permissions: []string{"generate"}, Restrictions: tc.r}
			key := Key{ApplicationID: app.ID, Kind: kind, Hash: hex.EncodeToString(hash[:])}
			if !ValidRestrictions(tc.kind, tc.r) {
				t.Fatal("valid restriction rejected")
			}
			if Authorized(key, app, secret, "generate", tc.origin, tc.address, tc.pkg, tc.fingerprint) != tc.want {
				t.Fatal("incorrect authorization decision")
			}
			app.Enabled = false
			if Authorized(key, app, secret, "generate", tc.origin, tc.address, tc.pkg, tc.fingerprint) {
				t.Fatal("disabled application authorized")
			}
		})
	}
}

func TestRestrictionValidation(t *testing.T) {
	for _, r := range []*Restrictions{
		{Origins: []string{"https://example.com/path"}},
		{Origins: []string{"https://example.com?x=1"}},
		{Origins: []string{"https://user@example.com"}},
		{Origins: []string{"ftp://example.com"}},
		{Origins: []string{"https://example.com#fragment"}},
		{Origins: make([]string, 101)},
	} {
		if ValidRestrictions("web", r) {
			t.Fatal("invalid web restriction accepted")
		}
	}
	if ValidRestrictions("backend", &Restrictions{PackageName: "com.example"}) {
		t.Fatal("cross-client restriction accepted")
	}
	if ValidRestrictions("android", &Restrictions{CertificateFingerprint: strings.Repeat("a", 129)}) {
		t.Fatal("oversized fingerprint accepted")
	}
}

func TestQuotaConfiguration(t *testing.T) {
	now := time.Date(2026, 11, 30, 23, 59, 0, 0, time.UTC)
	u, _, allowed := AdmitFor(Usage{}, now, 1)
	if !allowed || u.Used != 1 || u.Limit != 1 {
		t.Fatal("configured quota not applied")
	}
	if _, retry, allowed := AdmitFor(u, now, 1); allowed || retry != time.Minute {
		t.Fatal("quota or reset duration incorrect")
	}
	if next, _, allowed := AdmitFor(u, now.Add(time.Minute), 1); !allowed || next.Used != 1 {
		t.Fatal("quota not reset")
	}
	if CurrentUsageFor(Usage{}, now, 0).Limit != DailyLimit {
		t.Fatal("default quota not applied")
	}
}
