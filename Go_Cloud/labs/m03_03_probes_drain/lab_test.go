package probes

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"slices"
	"testing"
	"testing/synctest"
	"time"
)

func code(h http.HandlerFunc) int {
	w := httptest.NewRecorder()
	h(w, httptest.NewRequest("GET", "/", nil))
	return w.Code
}

func TestLivez_IgnoresDependencies(t *testing.T) {
	h := &Health{CheckTimeout: time.Second, Check: func(context.Context) error { return errors.New("db down") }}
	if got := code(h.Livez); got != 200 {
		t.Errorf("Livez with a broken database = %d, want 200, or Kubernetes restarts every pod", got)
	}
}

func TestReadyz(t *testing.T) {
	var dbErr error
	h := &Health{CheckTimeout: time.Second, Check: func(context.Context) error { return dbErr }}
	if got := code(h.Readyz); got != 200 {
		t.Errorf("Readyz with a healthy database = %d, want 200", got)
	}
	dbErr = errors.New("db down")
	if got := code(h.Readyz); got != 503 {
		t.Errorf("Readyz with a broken database = %d, want 503", got)
	}
}

func TestReadyz_TimesOut(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		h := &Health{CheckTimeout: 2 * time.Second, Check: func(ctx context.Context) error {
			select {
			case <-ctx.Done():
				return ctx.Err()
			case <-time.After(time.Minute):
				return nil
			}
		}}
		start := time.Now()
		if got := code(h.Readyz); got != 503 {
			t.Errorf("Readyz with a hanging database = %d, want 503", got)
		}
		if d := time.Since(start); d != 2*time.Second {
			t.Errorf("Readyz took %v, want CheckTimeout (2s)", d)
		}
	})
}

func TestDrain(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		h := &Health{CheckTimeout: time.Second, Check: func(context.Context) error { return nil }}
		start := time.Now()
		var order []string
		boom := errors.New("server: deadline")

		err := make(chan error, 1)
		go func() {
			err <- h.Drain(5*time.Second, 20*time.Second,
				func(ctx context.Context) error {
					order = append(order, "http")
					if d := time.Since(start); d != 5*time.Second {
						t.Errorf("first step ran after %v, want 5s", d)
					}
					if dl, ok := ctx.Deadline(); !ok || dl.Sub(start) != 25*time.Second {
						t.Errorf("deadline is %v after the start (set: %v), want 25s", dl.Sub(start), ok)
					}
					return boom
				},
				func(context.Context) error { order = append(order, "worker"); return nil },
				func(context.Context) error { order = append(order, "pool"); return nil },
			)
		}()

		time.Sleep(time.Second) // during the delay
		if got := code(h.Readyz); got != 503 {
			t.Errorf("Readyz while draining = %d, want 503", got)
		}
		if got := code(h.Livez); got != 200 {
			t.Errorf("Livez while draining = %d, want 200", got)
		}
		if e := <-err; !errors.Is(e, boom) {
			t.Errorf("Drain() = %v, want the step's error", e)
		}
		if !slices.Equal(order, []string{"http", "worker", "pool"}) {
			t.Errorf("steps ran as %v, want [http worker pool]", order)
		}
	})
}
