package incident

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"testing"
	"testing/synctest"
	"time"
)

func backend(d time.Duration, v string, err error) Backend {
	return func(ctx context.Context) (string, error) {
		select {
		case <-time.After(d):
			return v, err
		case <-ctx.Done():
			return "", ctx.Err()
		}
	}
}

func TestFirst_FastestWinsAndNothingLeaks(t *testing.T) {
	synctest.Test(t, func(t *testing.T) { // the bubble fails if a goroutine stays blocked
		start := time.Now()
		v, err := First(t.Context(), backend(time.Minute, "slow", nil), backend(time.Second, "fast", nil),
			backend(time.Second, "also fast", nil))
		if err != nil || !strings.Contains(v, "fast") {
			t.Errorf("First() = %q, %v", v, err)
		}
		if d := time.Since(start); d != time.Second {
			t.Errorf("First took %v, want 1s", d)
		}
		synctest.Wait()
	})
}

func TestFirst_SkipsFailures(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		v, err := First(t.Context(), backend(time.Second, "", errors.New("down")), backend(3*time.Second, "ok", nil))
		if v != "ok" || err != nil {
			t.Errorf("First() = %q, %v; want ok, nil", v, err)
		}
	})
}

func TestFirst_AllFail(t *testing.T) {
	down := errors.New("down")
	got := make(chan error, 1)
	go func() {
		_, err := First(t.Context(), backend(0, "", down), backend(0, "", down))
		got <- err
	}()
	select {
	case err := <-got:
		if !errors.Is(err, down) {
			t.Errorf("First() = %v, want an error that wraps a backend error", err)
		}
	case <-time.After(2 * time.Second):
		t.Error("First waits forever when every backend fails")
	}
}

func TestFirst_CallerGivesUp(t *testing.T) {
	ctx, cancel := context.WithTimeout(t.Context(), 20*time.Millisecond)
	defer cancel()
	got := make(chan error, 1)
	go func() { _, err := First(ctx, backend(time.Hour, "", nil)); got <- err }()
	select {
	case err := <-got:
		if !errors.Is(err, context.DeadlineExceeded) {
			t.Errorf("First() = %v, want DeadlineExceeded", err)
		}
	case <-time.After(2 * time.Second):
		t.Error("First ignores the caller's deadline")
	}
}

func TestRecent_IsBounded(t *testing.T) {
	r := NewRecent(100)
	for i := range 10_000 {
		if r.Add(fmt.Sprint(i)) {
			t.Fatalf("new id %d is reported as known", i)
		}
	}
	if n := r.Len(); n != 100 {
		t.Errorf("Len() = %d after 10,000 ids, want 100", n)
	}
}

func TestRecent_ForgetsTheOldest(t *testing.T) {
	r := NewRecent(3)
	for _, id := range []string{"a", "b", "c", "a", "d"} { // d pushes out a
		r.Add(id)
	}
	if !r.Add("b") || !r.Add("c") || !r.Add("d") {
		t.Error("b, c and d should be known")
	}
	if r.Add("a") {
		t.Error("a was the oldest and should be forgotten")
	}
}

type slowWriter struct {
	strings.Builder
	started, release chan struct{}
	once             bool
}

func (w *slowWriter) Write(p []byte) (int, error) {
	if !w.once {
		w.once = true
		close(w.started)
		<-w.release
	}
	return w.Builder.Write(p)
}

func TestCounters_SlowReaderBlocksNobody(t *testing.T) {
	c := &Counters{}
	for _, route := range []string{"b", "a", "b", "c"} {
		c.Inc(route)
	}
	w := &slowWriter{started: make(chan struct{}), release: make(chan struct{})}
	written := make(chan error, 1)
	go func() { written <- c.Write(w) }()
	<-w.started

	counted := make(chan struct{})
	go func() { c.Inc("a"); close(counted) }()
	select {
	case <-counted:
	case <-time.After(time.Second):
		t.Error("Inc is blocked while a slow client reads the metrics")
	}
	close(w.release)
	if err := <-written; err != nil {
		t.Fatal(err)
	}
	if got := w.String(); got != "a 1\nb 2\nc 1\n" {
		t.Errorf("output = %q, want sorted routes from the moment Write was called", got)
	}
}
