package resilience

import (
	"context"
	"errors"
	"fmt"
	"slices"
	"sync/atomic"
	"testing"
	"testing/synctest"
	"time"
)

var errDown = errors.New("connection refused")

func TestRetry_BacksOff(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		start := time.Now()
		var at []time.Duration
		err := Retry(t.Context(), 4, 100*time.Millisecond, func(context.Context) error {
			at = append(at, time.Since(start))
			return errDown
		})
		if !errors.Is(err, errDown) {
			t.Errorf("Retry() = %v, want an error that wraps the last one", err)
		}
		want := []time.Duration{0, 100 * time.Millisecond, 300 * time.Millisecond, 700 * time.Millisecond}
		if !slices.Equal(at, want) {
			t.Errorf("calls at %v, want %v", at, want)
		}
		if d := time.Since(start); d != 700*time.Millisecond {
			t.Errorf("Retry took %v, want 700ms: do not wait after the last attempt", d)
		}
	})
}

func TestRetry_StopsOnSuccessAndPermanent(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		calls := 0
		err := Retry(t.Context(), 5, time.Second, func(context.Context) error {
			if calls++; calls < 3 {
				return errDown
			}
			return nil
		})
		if err != nil || calls != 3 {
			t.Errorf("Retry() = %v after %d calls, want nil after 3", err, calls)
		}
		calls = 0
		err = Retry(t.Context(), 5, time.Second, func(context.Context) error {
			calls++
			return fmt.Errorf("status 422: %w", ErrPermanent)
		})
		if !errors.Is(err, ErrPermanent) || calls != 1 {
			t.Errorf("Retry() = %v after %d calls, want ErrPermanent after 1", err, calls)
		}
	})
}

func TestRetry_StopsOnCancel(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		ctx, cancel := context.WithTimeout(t.Context(), 1500*time.Millisecond)
		defer cancel()
		start := time.Now()
		err := Retry(ctx, 10, time.Second, func(context.Context) error { return errDown })
		if !errors.Is(err, context.DeadlineExceeded) {
			t.Errorf("Retry() = %v, want DeadlineExceeded", err)
		}
		if d := time.Since(start); d != 1500*time.Millisecond {
			t.Errorf("Retry returned after %v, want 1.5s", d)
		}
	})
}

func TestBreaker(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		b := &Breaker{MaxFailures: 3, OpenFor: 10 * time.Second}
		calls := 0
		do := func(result error) error {
			return b.Do(func() error { calls++; return result })
		}
		_, _, _ = do(errDown), do(errDown), do(nil) // success resets the count
		for range 3 {
			if err := do(errDown); !errors.Is(err, errDown) {
				t.Fatalf("closed breaker returned %v, want the error of op", err)
			}
		}
		calls = 0
		if err := do(nil); !errors.Is(err, ErrOpen) || calls != 0 {
			t.Fatalf("open breaker: err = %v, calls = %d; want ErrOpen and no call", err, calls)
		}
		time.Sleep(10 * time.Second)
		if err := do(errDown); !errors.Is(err, errDown) || calls != 1 {
			t.Fatalf("trial call: err = %v, calls = %d; want it to reach op", err, calls)
		}
		if err := do(nil); !errors.Is(err, ErrOpen) {
			t.Fatalf("after a failed trial: err = %v, want ErrOpen again", err)
		}
		time.Sleep(10 * time.Second)
		if err := do(nil); err != nil {
			t.Fatalf("successful trial = %v", err)
		}
		if err := do(errDown); !errors.Is(err, errDown) {
			t.Fatalf("after a successful trial: err = %v, want a closed breaker", err)
		}
		if err := do(nil); err != nil {
			t.Fatalf("one failure must not open the breaker, got %v", err)
		}
	})
}

func TestBreaker_OneTrialAtATime(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		b := &Breaker{MaxFailures: 1, OpenFor: time.Second}
		_ = b.Do(func() error { return errDown })
		time.Sleep(time.Second)
		var reached, rejected atomic.Int64
		for range 20 {
			go func() {
				err := b.Do(func() error {
					reached.Add(1)
					time.Sleep(time.Minute)
					return nil
				})
				if errors.Is(err, ErrOpen) {
					rejected.Add(1)
				}
			}()
		}
		time.Sleep(time.Second)
		if reached.Load() != 1 || rejected.Load() != 19 {
			t.Errorf("trial calls = %d, rejected at once = %d; want 1 and 19", reached.Load(), rejected.Load())
		}
		time.Sleep(time.Minute)
	})
}
