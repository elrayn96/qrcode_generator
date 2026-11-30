package validation

import "testing"

func TestStrictJSON(t *testing.T) {
	for _, tc := range []struct {
		input string
		valid bool
	}{
		{`{"data":{"text":"a"}}`, true},
		{`{"style":{"modules":{"color":"#000000","color":"#FFFFFF"}}}`, false},
		{`{"name":null}`, false},
		{`{"values":[{"name":"a"},null]}`, false},
		{`{"name":"a"} {}`, false},
		{`{"name":"a","\u006eame":"b"}`, false},
		{`{"values":[1,true,"ok"]}`, true},
		{`{"values":[1,]}`, false},
	} {
		if (StrictJSON([]byte(tc.input)) == nil) != tc.valid {
			t.Fatalf("invalid decision for %q", tc.input)
		}
	}
}
