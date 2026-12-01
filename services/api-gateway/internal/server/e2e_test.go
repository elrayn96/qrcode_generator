package server

import (
	"bytes"
	"encoding/base64"
	"encoding/json"
	"fmt"
	"image"
	"image/color"
	"image/png"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"

	"github.com/elrayn96/qrcode_generator/services/api-gateway/internal/config"
)

func engineFor(t testing.TB) string {
	t.Helper()
	url := os.Getenv("GQR_E2E_ENGINE_URL")
	if url == "" {
		t.Skip("real local motor opt-in")
	}
	return url
}

func payload(t testing.TB, format string, size int, enhanced bool) []byte {
	t.Helper()
	style := map[string]any{}
	if enhanced {
		img := image.NewRGBA(image.Rect(0, 0, 80, 40))
		for y := 0; y < 40; y++ {
			for x := 0; x < 80; x++ {
				img.Set(x, y, color.RGBA{R: 24, G: 58, B: 89, A: 255})
			}
		}
		var buf bytes.Buffer
		if err := png.Encode(&buf, img); err != nil {
			t.Fatal("synthetic logo failed")
		}
		style["logo"] = map[string]any{"mediaType": "image/png", "base64": base64.StdEncoding.EncodeToString(buf.Bytes()), "scale": 0.1, "padding": 1}
		style["frame"] = map[string]any{"label": "Leia o QR", "position": "bottom"}
	}
	data, err := json.Marshal(map[string]any{"type": "text", "data": map[string]string{"text": "ntizoconnect"}, "output": map[string]any{"format": format, "size": size}, "options": map[string]string{"errorCorrection": "H"}, "style": style})
	if err != nil {
		t.Fatal("payload failed")
	}
	return data
}

func TestLocalMotor(t *testing.T) {
	g, closeEngine := NewManaged(config.Config{QREngineURL: engineFor(t), WorkerCount: 2, QueueCapacity: 8, RequestTimeout: 15 * time.Second}, nil)
	defer closeEngine()
	for _, c := range []struct {
		format, path string
		size         int
		enhanced     bool
	}{{"png", "generate", 512, false}, {"svg", "generate", 512, false}, {"png", "preview", 256, true}, {"png", "generate", 1024, true}, {"svg", "generate", 1024, true}} {
		r := httptest.NewRequest("POST", "/v1/qr/"+c.path, bytes.NewReader(payload(t, c.format, c.size, c.enhanced)))
		r.Header.Set("Content-Type", "application/json")
		w := httptest.NewRecorder()
		g.ServeHTTP(w, r)
		if w.Code != 200 || w.Header().Get("Cache-Control") != "no-store" || w.Header().Get("X-Request-ID") == "" {
			t.Fatalf("motor response %d (format=%s path=%s size=%d enhanced=%t)", w.Code, c.format, c.path, c.size, c.enhanced)
		}
		if c.format == "png" {
			if _, err := png.Decode(bytes.NewReader(w.Body.Bytes())); err != nil {
				t.Fatal("invalid PNG")
			}
		} else if !strings.Contains(w.Body.String(), "<svg") {
			t.Fatal("invalid SVG")
		}
	}
}

func BenchmarkLocalMotor(b *testing.B) {
	url := engineFor(b)
	for _, c := range []struct {
		format, path string
		size         int
		enhanced     bool
	}{{"png", "generate", 256, false}, {"png", "generate", 2048, true}, {"svg", "generate", 512, false}, {"svg", "generate", 2048, true}, {"png", "preview", 512, true}} {
		b.Run(fmt.Sprintf("%s/%s/%d/complex=%t", c.path, c.format, c.size, c.enhanced), func(b *testing.B) {
			g, closeEngine := NewManaged(config.Config{QREngineURL: url, WorkerCount: 2, QueueCapacity: 8, RequestTimeout: 15 * time.Second}, nil)
			defer closeEngine()
			data := payload(b, c.format, c.size, c.enhanced)
			b.ReportAllocs()
			b.ResetTimer()
			for i := 0; i < b.N; i++ {
				r := httptest.NewRequest("POST", "/v1/qr/"+c.path, bytes.NewReader(data))
				r.RemoteAddr = fmt.Sprintf("192.0.2.%d:123", i%250+1)
				r.Header.Set("Content-Type", "application/json")
				w := httptest.NewRecorder()
				g.ServeHTTP(w, r)
				if w.Code != 200 {
					b.Fatalf("motor response %d", w.Code)
				}
			}
		})
	}
}
