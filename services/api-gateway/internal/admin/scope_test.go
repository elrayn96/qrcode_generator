package admin

import (
	"strings"
	"testing"
)

func TestScope(t *testing.T) {
	for _, tc := range []struct {
		method, path string
		want         Scope
	}{
		{"GET", "v1/projects", Scope{Projects: Selection{All: true}}},
		{"POST", "v1/projects", Scope{Projects: Selection{All: true}}},
		{"GET", "v1/projects/p", Scope{Projects: Selection{ID: "p"}}},
		{"PATCH", "v1/projects/p", Scope{Projects: Selection{ID: "p"}}},
		{"DELETE", "v1/projects/p", Scope{Projects: Selection{ID: "p"}, Applications: Selection{Parent: "p"}}},
		{"GET", "v1/projects/p/applications", Scope{Projects: Selection{ID: "p"}, Applications: Selection{Parent: "p"}}},
		{"POST", "v1/projects/p/applications", Scope{Projects: Selection{ID: "p"}, Applications: Selection{All: true}}},
		{"GET", "v1/applications/a", Scope{Applications: Selection{ID: "a"}}},
		{"PATCH", "v1/applications/a", Scope{Applications: Selection{ID: "a"}}},
		{"DELETE", "v1/applications/a", Scope{Applications: Selection{ID: "a"}, Keys: Selection{Parent: "a"}, Usage: Selection{ID: "a"}}},
		{"GET", "v1/applications/a/keys", Scope{Applications: Selection{ID: "a"}, Keys: Selection{Parent: "a"}}},
		{"POST", "v1/applications/a/keys", Scope{Applications: Selection{ID: "a"}, Keys: Selection{All: true}}},
		{"GET", "v1/applications/a/usage", Scope{Applications: Selection{ID: "a"}, Usage: Selection{ID: "a"}}},
		{"DELETE", "v1/keys/k", Scope{Keys: Selection{ID: "k"}}},
	} {
		got, ok := scopeFor(tc.method, strings.Split(tc.path, "/"))
		if !ok || got != tc.want {
			t.Fatalf("scope mismatch for %s %s", tc.method, tc.path)
		}
	}
}
