package validation

import (
	"strings"
	"testing"
)

func TestJSONLimits(t *testing.T) {
	for _, data := range [][]byte{
		{0xff},
		[]byte(strings.Repeat("[", 34) + "0" + strings.Repeat("]", 34)),
		[]byte(`{"value":`),
	} {
		if StrictJSON(data) == nil {
			t.Fatal("invalid input accepted")
		}
	}
}
