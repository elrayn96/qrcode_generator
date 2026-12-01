package admin

import (
	"crypto/sha256"
	"crypto/subtle"
	"encoding/hex"
	"net"
	"net/url"
	"strings"
	"time"
)

type Restrictions struct {
	Origins                []string `json:"origins,omitempty"`
	IPs                    []string `json:"ips,omitempty"`
	PackageName            string   `json:"packageName,omitempty"`
	CertificateFingerprint string   `json:"certificateFingerprint,omitempty"`
}

func ValidRestrictions(kind string, r *Restrictions) bool {
	if r == nil {
		return true
	}
	if len(r.Origins) > 100 || len(r.IPs) > 100 || len(r.PackageName) > 256 || len(r.CertificateFingerprint) > 128 {
		return false
	}
	if kind != "web" && len(r.Origins) > 0 || kind != "backend" && len(r.IPs) > 0 || kind != "android" && (r.PackageName != "" || r.CertificateFingerprint != "") {
		return false
	}
	for _, origin := range r.Origins {
		u, err := url.Parse(origin)
		if err != nil || len(origin) > 512 || (u.Scheme != "https" && u.Scheme != "http") || u.Hostname() == "" || u.User != nil || u.Path != "" || u.RawQuery != "" || u.Fragment != "" || strings.Contains(u.Host, "*") || u.String() != origin {
			return false
		}
	}
	for _, ip := range r.IPs {
		if net.ParseIP(ip) == nil {
			return false
		}
	}
	return true
}

type Usage struct {
	Used       int       `json:"used"`
	Limit      int       `json:"limit"`
	ResetAt    time.Time `json:"resetAt"`
	Tokens     float64   `json:"-"`
	LastRefill time.Time `json:"-"`
	Completed  int       `json:"-"`
	Failed     int       `json:"-"`
}

const DailyLimit = 100

func validID(id string) bool {
	if len(id) != 48 {
		return false
	}
	_, err := hex.DecodeString(id)
	return err == nil && id == strings.ToLower(id)
}

func CurrentUsage(u Usage, now time.Time) Usage {
	return CurrentUsageFor(u, now, DailyLimit)
}
func CurrentUsageFor(u Usage, now time.Time, limit int) Usage {
	if limit <= 0 {
		limit = DailyLimit
	}
	now = now.UTC()
	reset := time.Date(now.Year(), now.Month(), now.Day()+1, 0, 0, 0, 0, time.UTC)
	if !u.ResetAt.Equal(reset) {
		return Usage{Limit: limit, ResetAt: reset, Tokens: 60, LastRefill: now}
	}
	u.Limit = limit
	return u
}

// Admit consumes one quota unit and one token in the same atomic store update.
func Admit(u Usage, now time.Time) (Usage, time.Duration, bool) {
	return AdmitFor(u, now, DailyLimit)
}
func AdmitFor(u Usage, now time.Time, limit int) (Usage, time.Duration, bool) {
	u = CurrentUsageFor(u, now, limit)
	if u.Used >= u.Limit {
		return u, u.ResetAt.Sub(now), false
	}
	if u.LastRefill.IsZero() {
		u.Tokens = 60
		u.LastRefill = now
	}
	elapsed := max(0, now.Sub(u.LastRefill).Seconds())
	u.Tokens = min(60, u.Tokens+elapsed)
	if u.Tokens < 1 {
		return u, time.Second, false
	}
	u.LastRefill = now
	u.Tokens--
	u.Used++
	return u, 0, true
}

func Authorized(k Key, a Application, secret, permission, origin, addr, pkg, fingerprint string) bool {
	h := sha256.Sum256([]byte(secret))
	if subtle.ConstantTimeCompare([]byte(k.Hash), []byte(hex.EncodeToString(h[:]))) != 1 || k.Revoked || !a.Enabled || k.ApplicationID != a.ID {
		return false
	}
	if a.Type == "backend" {
		if k.Kind != "private" || !strings.HasPrefix(secret, "qr_sk_") {
			return false
		}
	} else if (a.Type != "web" && a.Type != "android") || k.Kind != "public" || !strings.HasPrefix(secret, "qr_pk_") {
		return false
	}
	allowed := false
	for _, p := range a.Permissions {
		if p == permission {
			allowed = true
		}
	}
	if !allowed {
		return false
	}
	r := a.Restrictions
	if r == nil {
		return a.Type == "backend"
	}
	switch a.Type {
	case "web":
		for _, o := range r.Origins {
			if o == origin && origin != "" {
				return true
			}
		}
		return false
	case "android":
		return r.PackageName != "" && r.CertificateFingerprint != "" && r.PackageName == pkg && r.CertificateFingerprint == fingerprint
	case "backend":
		if len(r.IPs) == 0 {
			return true
		}
		host, _, err := net.SplitHostPort(addr)
		if err != nil {
			return false
		}
		for _, ip := range r.IPs {
			if net.ParseIP(ip).Equal(net.ParseIP(host)) {
				return true
			}
		}
	}
	return false
}
