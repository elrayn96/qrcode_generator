package server

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"errors"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/handlers"
	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/qrengine"
	"io"
	"log/slog"
	"mime"
	"net"
	"net/http"
	"strconv"
	"strings"
	"sync"
	"time"
)

type gateway struct {
	cfg              config.Config
	engine           *qrengine.Client
	slots, admission chan struct{}
	mu               sync.Mutex
	counts           map[string]bucket
	authorizer       Authorizer
}

type bucket struct { tokens float64; updated time.Time }

type Authorizer interface {
	Reserve(context.Context, string, string, string, string, string, string) (int, time.Duration)
}

func NewRouter() http.Handler {
	return New(config.Config{QREngineURL: "http://127.0.0.1:8001", WorkerCount: 2, QueueCapacity: 8, RequestTimeout: 15 * time.Second})
}
func New(cfg config.Config) http.Handler {
	return NewAuthorized(cfg,nil)
}
func NewAuthorized(cfg config.Config, authorizer Authorizer) http.Handler {
	g := &gateway{cfg: cfg, engine: qrengine.New(cfg.QREngineURL), slots: make(chan struct{}, cfg.WorkerCount), admission: make(chan struct{}, cfg.WorkerCount+cfg.QueueCapacity), counts: make(map[string]bucket), authorizer: authorizer}
	m := http.NewServeMux()
	m.HandleFunc("GET /healthz", health)
	m.HandleFunc("GET /readyz", g.ready)
	m.HandleFunc("POST /v1/qr/generate", g.render)
	m.HandleFunc("POST /v1/qr/preview", g.render)
	m.HandleFunc("GET /v1/templates", func(w http.ResponseWriter, r *http.Request) {
		id := requestID()
		select { case g.admission<-struct{}{}: defer func(){<-g.admission}(); default: problem(w,503,"queue_full",id);return }
		ctx,cancel:=context.WithTimeout(r.Context(),cfg.RequestTimeout);defer cancel()
		if !g.credentials(w,r,id) || !g.authorize(ctx,w,r,id,"templates") { return }
		w.Header().Set("X-Request-ID",id)
		w.Header().Set("Cache-Control","no-store")
		w.Header().Set("Content-Type", "application/json")
		io.WriteString(w, `[{"id":"classic","name":"Clássico","style":{"modules":{"shape":"square","color":"#000000"},"background":{"color":"#FFFFFF"}}},{"id":"rounded","name":"Arredondado","style":{"modules":{"shape":"rounded","color":"#183A59"},"background":{"color":"#FFFFFF"}}}]`)
	})
	return m
}
func health(w http.ResponseWriter, r *http.Request) {
	w.Header().Set("Content-Type", "application/json")
	json.NewEncoder(w).Encode(map[string]string{"status": "ok", "service": "api-gateway"})
}
func problem(w http.ResponseWriter, status int, code, id string) {
	w.Header().Set("Content-Type", "application/problem+json")
	w.Header().Set("Cache-Control", "no-store")
	w.Header().Set("X-Request-ID", id)
	if (status == 429 || status == 503) && w.Header().Get("Retry-After")=="" {
		w.Header().Set("Retry-After", "1")
	}
	w.WriteHeader(status)
	json.NewEncoder(w).Encode(map[string]any{"type": "about:blank", "title": http.StatusText(status), "status": status, "code": code, "requestId": id})
}
func requestID() string {
	var b [16]byte
	if _, err := rand.Read(b[:]); err != nil {
		panic(err)
	}
	return hex.EncodeToString(b[:])
}
func (g *gateway) ready(w http.ResponseWriter, r *http.Request) {
	ctx, cancel := context.WithTimeout(r.Context(), 2*time.Second)
	defer cancel()
	if !g.engine.Ready(ctx) {
		problem(w, 503, "engine_unavailable", requestID())
		return
	}
	health(w, r)
}
func (g *gateway) allow(addr string) bool {
	host, _, err := net.SplitHostPort(addr)
	if err != nil {
		host = addr
	}
	g.mu.Lock()
	defer g.mu.Unlock()
	now := time.Now()
	b,ok:=g.counts[host]
	if !ok {
		if len(g.counts)>=10000 { for k,v:=range g.counts { if now.Sub(v.updated)>=time.Minute { delete(g.counts,k) } };if len(g.counts)>=10000{return false} }
		b=bucket{60,now}
	}
	b.tokens=min(60,b.tokens+now.Sub(b.updated).Seconds());b.updated=now
	if b.tokens<1 {g.counts[host]=b;return false};b.tokens--;g.counts[host]=b
	return true
}
func (g *gateway) credentials(w http.ResponseWriter,r *http.Request,id string) bool {
	keys:=r.Header.Values("X-API-Key")
	if len(r.Header.Values("Authorization"))>0 || len(keys)>1 || (len(keys)==1 && (g.authorizer==nil || len(keys[0])!=54 || (!strings.HasPrefix(keys[0],"qr_pk_") && !strings.HasPrefix(keys[0],"qr_sk_")))) {problem(w,401,"invalid_credentials",id);return false}
	if len(keys)==1 {if _,err:=hex.DecodeString(keys[0][6:]);err!=nil{problem(w,401,"invalid_credentials",id);return false}}
	if !g.allow(r.RemoteAddr) {problem(w,429,"rate_limit",id);return false};return true
}
func (g *gateway) authorize(ctx context.Context,w http.ResponseWriter,r *http.Request,id,permission string) bool {
	key:=r.Header.Get("X-API-Key");if key==""{return true}
	status,retry:=g.authorizer.Reserve(ctx,key,permission,r.Header.Get("Origin"),r.RemoteAddr,r.Header.Get("X-Android-Package"),r.Header.Get("X-Android-Certificate"))
	if status==200{return true};if retry>0{w.Header().Set("Retry-After",strconv.FormatInt(int64((retry+time.Second-1)/time.Second),10))}
	code:="invalid_credentials";switch status{case 403:code="forbidden";case 429:code="quota_exceeded";case 503:code="storage_unavailable"};problem(w,status,code,id);return false
}
func (g *gateway) render(w http.ResponseWriter, r *http.Request) {
	id := requestID()
	start := time.Now()
	defer func() { slog.Info("render", "request_id", id, "duration_ms", time.Since(start).Milliseconds()) }()
	if !g.credentials(w,r,id){return}
	mt, _, err := mime.ParseMediaType(r.Header.Get("Content-Type"))
	if err != nil || mt != "application/json" {
		problem(w, 415, "unsupported_media_type", id)
		return
	}
	select {
	case g.admission <- struct{}{}:
		defer func() { <-g.admission }()
	default:
		problem(w, 503, "queue_full", id)
		return
	}
	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)
	body, err := io.ReadAll(r.Body)
	if err != nil {
		var tooLarge *http.MaxBytesError
		if !errors.As(err, &tooLarge) {
			problem(w, 400, "invalid_body", id)
			return
		}
		problem(w, 413, "body_too_large", id)
		return
	}
	if !json.Valid(body) {
		problem(w, 400, "invalid_json", id)
		return
	}
	canonical, err := handlers.Canonical(body, strings.HasSuffix(r.URL.Path, "/preview"))
	if err != nil {
		problem(w, 422, "invalid_request", id)
		return
	}
	ctx, cancel := context.WithTimeout(r.Context(), g.cfg.RequestTimeout)
	defer cancel()
	permission:="generate";if strings.HasSuffix(r.URL.Path,"/preview"){permission="preview"}
	if !g.authorize(ctx,w,r,id,permission){return}
	select {
	case g.slots <- struct{}{}:
		defer func() { <-g.slots }()
	case <-ctx.Done():
		problem(w, 504, "timeout", id)
		return
	}
	data, media, status := g.engine.Render(ctx, canonical)
	if status != 200 {
		problem(w, status, "render_failed", id)
		return
	}
	w.Header().Set("Content-Type", media)
	w.Header().Set("Cache-Control", "no-store")
	w.Header().Set("X-Content-Type-Options", "nosniff")
	w.Header().Set("X-Request-ID", id)
	w.Write(data)
}
