package firstprogram

import "testing"

func TestReachable(t *testing.T) {
	for status, want := range map[int]bool{199: false, 200: true, 204: true, 299: true, 300: false, 500: false} {
		if got := Reachable(status); got != want {
			t.Errorf("Reachable(%d) = %v, want %v", status, got, want)
		}
	}
}

func TestSummarize(t *testing.T) {
	healthy, failing := Summarize([]int{200, 201, 404, 500, 204})
	if healthy != 3 || failing != 2 {
		t.Errorf("Summarize() = (%d, %d), want (3, 2)", healthy, failing)
	}
	if healthy, failing := Summarize(nil); healthy != 0 || failing != 0 {
		t.Errorf("Summarize(nil) = (%d, %d), want (0, 0)", healthy, failing)
	}
}

func TestLabel(t *testing.T) {
	for status, want := range map[int]string{200: "ok", 404: "client error", 499: "client error", 503: "server error", 302: "other", 600: "other"} {
		if got := Label(status); got != want {
			t.Errorf("Label(%d) = %q, want %q", status, got, want)
		}
	}
}
