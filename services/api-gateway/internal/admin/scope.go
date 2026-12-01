package admin

import "context"

// Scope identifies the minimum resources required for an administrative operation.
// An empty selection means the callback must not inspect or modify that collection.
type Selection struct {
	All    bool
	ID     string
	Parent string
}

type Scope struct {
	Projects, Applications, Keys, Usage Selection
}

type ScopedStore interface {
	UpdateScoped(context.Context, string, Scope, func(*State) error) error
}

func scopeFor(method string, p []string) (Scope, bool) {
	var s Scope
	if len(p) < 2 || p[0] != "v1" {
		return s, false
	}
	switch p[1] {
	case "projects":
		if len(p) == 2 && (method == "GET" || method == "POST") {
			s.Projects.All = true
			return s, true
		}
		if len(p) < 3 {
			return s, false
		}
		s.Projects.ID = p[2]
		if len(p) == 3 {
			switch method {
			case "GET", "PATCH":
				return s, true
			case "DELETE":
				s.Applications.Parent = p[2]
				return s, true
			}
		}
		if len(p) == 4 && p[3] == "applications" {
			switch method {
			case "GET":
				s.Applications.Parent = p[2]
				return s, true
			case "POST":
				s.Applications.All = true
				return s, true
			}
		}
	case "applications":
		if len(p) < 3 {
			return s, false
		}
		s.Applications.ID = p[2]
		if len(p) == 3 {
			switch method {
			case "GET", "PATCH":
				return s, true
			case "DELETE":
				s.Keys.Parent = p[2]
				s.Usage.ID = p[2]
				return s, true
			}
		}
		if len(p) == 4 {
			switch p[3] {
			case "keys":
				switch method {
				case "GET":
					s.Keys.Parent = p[2]
					return s, true
				case "POST":
					s.Keys.All = true
					return s, true
				}
			case "usage":
				if method == "GET" {
					s.Usage.ID = p[2]
					return s, true
				}
			}
		}
	case "keys":
		if len(p) == 3 && method == "DELETE" {
			s.Keys.ID = p[2]
			return s, true
		}
	}
	return s, false
}
