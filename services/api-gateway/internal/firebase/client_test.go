package firebase

import (
	"context"
	"errors"
	gatewayauth "github.com/elrayn96/qrcode_generator/services/api-gateway/internal/auth"
	"os"
	"testing"
	"time"
)

func TestMissingProject(t *testing.T) {
	if _, e := Open(context.Background(), "", ""); e == nil {
		t.Fatal("expected error")
	}
}
func TestIntegration(t *testing.T) {
	if os.Getenv("GQR_FIREBASE_INTEGRATION") != "1" {
		t.Skip("opt-in integration")
	}
	if os.Getenv("GQR_TEST_UID") == "" {
		t.Skip("GQR_TEST_UID not set; storage integration runs independently")
	}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	c, e := Open(ctx, os.Getenv("FIREBASE_PROJECT_ID"), os.Getenv("GOOGLE_APPLICATION_CREDENTIALS"))
	if e != nil {
		t.Fatal("initialization failed")
	}
	defer c.Close()
	if _, e = c.Auth.GetUser(ctx, os.Getenv("GQR_TEST_UID")); e != nil {
		t.Fatal("auth lookup failed")
	}
}

func TestIDTokenIntegration(t *testing.T) {
	if os.Getenv("GQR_FIREBASE_INTEGRATION") != "1" || os.Getenv("GQR_TEST_ID_TOKEN") == "" {
		t.Skip("opt-in Firebase test identity required")
	}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	c, err := Open(ctx, os.Getenv("FIREBASE_PROJECT_ID"), os.Getenv("GOOGLE_APPLICATION_CREDENTIALS"))
	if err != nil {
		t.Fatal("Firebase unavailable")
	}
	defer c.Close()
	uid, err := c.Verify(ctx, os.Getenv("GQR_TEST_ID_TOKEN"))
	if err != nil || uid == "" {
		t.Fatal("test identity was not verified")
	}
	if expected := os.Getenv("GQR_TEST_UID"); expected != "" && uid != expected {
		t.Fatal("test identity mismatch")
	}
	if _, err = c.Verify(ctx, "not-an-id-token"); !errors.Is(err, gatewayauth.ErrUnauthorized) {
		t.Fatal("invalid token not rejected")
	}
}

func TestInvalidIDTokenIntegration(t *testing.T) {
	if os.Getenv("GQR_FIREBASE_INTEGRATION") != "1" {
		t.Skip("opt-in Firebase integration")
	}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	c, err := Open(ctx, os.Getenv("FIREBASE_PROJECT_ID"), os.Getenv("GOOGLE_APPLICATION_CREDENTIALS"))
	if err != nil {
		t.Fatal("Firebase unavailable")
	}
	defer c.Close()
	if _, err := c.Verify(ctx, "not-an-id-token"); !errors.Is(err, gatewayauth.ErrUnauthorized) {
		t.Fatal("invalid token not rejected")
	}
}
