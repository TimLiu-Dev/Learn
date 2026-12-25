package canary

import (
	"testing"
	"time"
)

func TestDecide(t *testing.T) {
	p := Policy{MinRequests: 500, MaxErrorIncrease: 0.01, MaxSlowdown: 1.5, HardErrors: 50}
	stable := Stats{Requests: 10_000, Errors: 20, P99: 200 * time.Millisecond} // 0.2% errors
	tests := []struct {
		name           string
		stable, canary Stats
		want           Decision
	}{
		{"healthy", stable, Stats{1000, 3, 210 * time.Millisecond}, Promote},
		{"too little traffic to know", stable, Stats{100, 1, 900 * time.Millisecond}, Wait},
		{"no traffic yet", stable, Stats{}, Wait},
		{"clearly broken before the minimum", stable, Stats{60, 55, 0}, Rollback},
		{"more errors than stable", stable, Stats{1000, 20, 200 * time.Millisecond}, Rollback},
		{"slower than allowed", stable, Stats{1000, 2, 301 * time.Millisecond}, Rollback},
		{"exactly at the latency limit", stable, Stats{1000, 2, 300 * time.Millisecond}, Promote},
		{"both suffer from the same outage", Stats{10_000, 800, 200 * time.Millisecond},
			Stats{600, 48, 200 * time.Millisecond}, Promote},
		{"first release, no stable version", Stats{}, Stats{1000, 2, time.Second}, Promote},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			if got := Decide(tc.stable, tc.canary, p); got != tc.want {
				t.Errorf("Decide() = %s, want %s", got, tc.want)
			}
		})
	}
}

func TestNextWeight(t *testing.T) {
	steps := []int{5, 25, 50}
	tests := []struct {
		current int
		d       Decision
		want    int
	}{{0, Promote, 5}, {5, Promote, 25}, {30, Promote, 50}, {50, Promote, 100}, {100, Promote, 100},
		{25, Wait, 25}, {25, Rollback, 0}}
	for _, tc := range tests {
		if got := NextWeight(steps, tc.current, tc.d); got != tc.want {
			t.Errorf("NextWeight(%v, %d, %s) = %d, want %d", steps, tc.current, tc.d, got, tc.want)
		}
	}
}
