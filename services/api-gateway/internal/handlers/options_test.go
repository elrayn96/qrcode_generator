package handlers

import (
	"encoding/json"
	"testing"
)

func TestOutputAndStyleContract(t *testing.T) {
	for _, tc := range []struct {
		name, fields string
		ok           bool
	}{
		{"PNG", `,"output":{"format":"png","size":128,"margin":4}`, true},
		{"SVG", `,"output":{"format":"svg","size":2048,"margin":32}`, true},
		{"size too small", `,"output":{"size":127}`, false},
		{"size too large", `,"output":{"size":2049}`, false},
		{"invalid margin", `,"output":{"margin":3}`, false},
		{"invalid format", `,"output":{"format":"pdf"}`, false},
		{"invalid size type", `,"output":{"size":"512"}`, false},
		{"unknown output", `,"output":{"quality":100}`, false},
		{"valid correction", `,"options":{"errorCorrection":"H"}`, true},
		{"invalid correction", `,"options":{"errorCorrection":"X"}`, false},
		{"unknown option", `,"options":{"version":2}`, false},
		{"valid style", `,"style":{"modules":{"shape":"rounded"},"frame":{"label":"QR"}}`, true},
		{"unknown style", `,"style":{"unknown":{}}`, false},
		{"style not object", `,"style":{"modules":[]}`, false},
	} {
		t.Run(tc.name, func(t *testing.T) {
			body := `{"type":"text","data":{"text":"test"}` + tc.fields + `}`
			result, err := Canonical([]byte(body), false)
			if (err == nil) != tc.ok {
				t.Fatal("incorrect validation decision")
			}
			if tc.ok && !json.Valid(result) {
				t.Fatal("invalid canonical JSON")
			}
		})
	}
}
