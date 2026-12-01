package main

import (
	"context"
	"errors"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/admin"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/auth"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/firebase"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/server"
	"log"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"
)

func main() {
	if err := run(); err != nil {
		log.Fatal(err)
	}
}

func run() error {
	cfg, err := config.Load()
	if err != nil {
		return err
	}
	var level slog.Level
	if err = level.UnmarshalText([]byte(cfg.LogLevel)); err != nil {
		return err
	}
	slog.SetDefault(slog.New(slog.NewJSONHandler(os.Stderr, &slog.HandlerOptions{Level: level})))
	var client *firebase.Client
	var authorizer server.Authorizer
	var store admin.Store
	var verifier auth.Verifier
	if cfg.FirebaseProjectID != "" {
		ctx, cancel := context.WithTimeout(context.Background(), cfg.RequestTimeout)
		var e error
		client, e = firebase.Open(ctx, cfg.FirebaseProjectID, cfg.GoogleCredentials)
		cancel()
		if e != nil {
			return errors.New("Firebase initialization failed")
		}
		defer client.Close()
		client.DailyQuota = cfg.DailyQuota
		authorizer, store, verifier = client, client, client
	}
	public, closeEngine := server.NewManaged(cfg, authorizer)
	defer closeEngine()
	mux := http.NewServeMux()
	mux.Handle("/", public)
	a := admin.HandlerWithQuota(store, verifier, cfg.DailyQuota)
	for _, p := range []string{"/v1/projects", "/v1/projects/", "/v1/applications/", "/v1/keys/"} {
		mux.Handle(p, a)
	}
	var handler http.Handler = mux
	s := &http.Server{Addr: cfg.Address(), Handler: handler, ReadHeaderTimeout: 5 * time.Second, ReadTimeout: 15 * time.Second, WriteTimeout: cfg.RequestTimeout + 20*time.Second, IdleTimeout: 60 * time.Second, MaxHeaderBytes: 32 << 10}
	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()
	done := make(chan error, 1)
	go func() { done <- s.ListenAndServe() }()
	log.Printf("GQR API Gateway iniciado em %s", cfg.Address())
	select {
	case err = <-done:
		if !errors.Is(err, http.ErrServerClosed) {
			return err
		}
	case <-ctx.Done():
		c, cancel := context.WithTimeout(context.Background(), cfg.RequestTimeout+time.Second)
		defer cancel()
		if err = s.Shutdown(c); err != nil {
			s.Close()
			return err
		}
	}
	return nil
}
