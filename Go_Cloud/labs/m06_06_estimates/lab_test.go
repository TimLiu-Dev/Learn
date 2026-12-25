package estimate

import (
	"math"
	"testing"
	"time"
)

func near(t *testing.T, what string, got, want float64) {
	t.Helper()
	if math.Abs(got-want) > 1e-6*math.Max(1, math.Abs(want)) {
		t.Errorf("%s = %v, want %v", what, got, want)
	}
}

func TestInFlight(t *testing.T) {
	near(t, "400 per second at 50ms", InFlight(400, 50*time.Millisecond), 20)
	near(t, "400 per second at 2s, when the database is slow", InFlight(400, 2*time.Second), 800)
}

func TestPods(t *testing.T) {
	tests := []struct {
		perSecond     float64
		latency       time.Duration
		perPod, spare int
		want          int
	}{
		{4000, 50 * time.Millisecond, 100, 1, 3},  // exactly 2, plus 1
		{4100, 50 * time.Millisecond, 100, 1, 4},  // 2.05 becomes 3, plus 1
		{10, 100 * time.Millisecond, 100, 2, 3},   // a tiny service still needs one pod
		{1000, 300 * time.Millisecond, 10, 0, 30}, // no rounding error
	}
	for _, tc := range tests {
		if got := Pods(tc.perSecond, tc.latency, tc.perPod, tc.spare); got != tc.want {
			t.Errorf("Pods(%v, %v, %d, %d) = %d, want %d", tc.perSecond, tc.latency, tc.perPod, tc.spare, got, tc.want)
		}
	}
}

func TestStorage(t *testing.T) {
	near(t, "5M rows a day, 200 bytes, one year, 3 copies", StorageGB(5_000_000, 200, 365, 3), 1095)
	near(t, "large numbers must not overflow", StorageGB(50_000_000_000, 10_000, 3650, 3), 5.475e9)
}

func TestAvailability(t *testing.T) {
	near(t, "three services in a chain", Chain(0.999, 0.999, 0.999), 0.997002999)
	near(t, "two independent databases", AnyOf(0.99, 0.99), 0.9999)
	near(t, "nothing needed", Chain(), 1)
	near(t, "nothing available", AnyOf(), 0)
	near(t, "app needs a gateway and one of two databases", Chain(0.999, AnyOf(0.99, 0.99)), 0.9989001)
}

func TestDowntime(t *testing.T) {
	for availability, want := range map[float64]time.Duration{
		0.99: 7*time.Hour + 12*time.Minute, 0.999: 43*time.Minute + 12*time.Second, 1: 0,
	} {
		if got := Downtime(availability); (got - want).Abs() > time.Millisecond {
			t.Errorf("Downtime(%v) = %v, want %v", availability, got, want)
		}
	}
}
