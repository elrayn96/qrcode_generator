package auth

import (
	"context"
	"errors"
	"net/http/httptest"
	"testing"
)

type fake struct{}

type unavailable struct{}

func (unavailable) Verify(context.Context, string) (string, error) { return "", ErrUnavailable }

func TestUnavailable(t *testing.T) {
	r := httptest.NewRequest("GET", "/v1/projects", nil)
	r.Header.Set("Authorization", "Bearer valid")
	if _, err := Authenticate(r, unavailable{}); !errors.Is(err, ErrUnavailable) {
		t.Fatal("incorrect failure classification")
	}
}

func (fake) Verify(_ context.Context, t string) (string, error) {
	if t == "valid" {
		return "uid", nil
	}
	return "", errors.New("invalid")
}
func TestAuthenticate(t *testing.T) {
	for _, x := range []struct {
		header, key string
		ok          bool
	}{{"Bearer valid", "", true}, {"bearer valid", "", true}, {"Bearer invalid", "", false}, {"", "", false}, {"Basic valid", "", false}, {"Bearer valid", "key", false}, {"Bearer valid extra", "", false}} {
		r := httptest.NewRequest("GET", "/", nil)
		r.Header.Set("Authorization", x.header)
		if x.key != "" {
			r.Header.Set("X-API-Key", x.key)
		}
		u, e := Authenticate(r, fake{})
		if (e == nil) != x.ok || (x.ok && u != "uid") {
			t.Fatal(x)
		}
	}
}

func BenchmarkAuthenticate(b *testing.B) {
	r := httptest.NewRequest("GET", "/v1/projects", nil)
	r.Header.Set("Authorization", "Bearer valid")
	b.ReportAllocs()
	for i := 0; i < b.N; i++ {
		if _, err := Authenticate(r, fake{}); err != nil {
			b.Fatal(err)
		}
	}
}
