package main

import (
	"net"
	"testing"
)

func clearGatewayEnvironment(t *testing.T) {
	t.Helper()
	for _, key := range []string{
		"API_HOST", "API_PORT", "QR_ENGINE_URL", "APP_ENV", "LOG_LEVEL",
		"WORKER_COUNT", "QUEUE_CAPACITY", "REQUEST_TIMEOUT_SECONDS",
		"CACHE_TTL_SECONDS", "DAILY_QUOTA", "FIREBASE_PROJECT_ID",
		"GOOGLE_APPLICATION_CREDENTIALS",
	} {
		t.Setenv(key, "")
	}
}

func TestRunRejectsInvalidConfig(t *testing.T) {
	clearGatewayEnvironment(t)
	t.Setenv("API_PORT", "invalid")
	if err := run(); err == nil {
		t.Fatal("invalid configuration accepted")
	}
}

func TestRunFailsOnOccupiedPort(t *testing.T) {
	clearGatewayEnvironment(t)
	listener, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal("cannot open test listener")
	}
	defer listener.Close()
	_, port, err := net.SplitHostPort(listener.Addr().String())
	if err != nil {
		t.Fatal("cannot determine test port")
	}
	t.Setenv("API_HOST", "127.0.0.1")
	t.Setenv("API_PORT", port)
	if err := run(); err == nil {
		t.Fatal("occupied port accepted")
	}
}
