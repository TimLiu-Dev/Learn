package fetcher

import (
	"context"
	"errors"
	"testing"
	"testing/synctest"
	"time"
)

func TestFetchWithTimeout_ReturnsWorkerResult(t *testing.T) {
	val, err := FetchWithTimeout(t.Context(), time.Second, func(context.Context) (string, error) {
		return "ok", nil
	})
	if err != nil || val != "ok" {
		t.Fatalf("got (%q, %v), want (ok, nil)", val, err)
	}
}

// The worker ignores ctx and finishes long after the deadline. If the result
// channel is unbuffered, its goroutine blocks on send forever and synctest
// fails this test with "blocked goroutines remain".
func TestFetchWithTimeout_DeadlineWithoutLeak(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		start := time.Now()
		_, err := FetchWithTimeout(t.Context(), time.Second, func(context.Context) (string, error) {
			time.Sleep(time.Hour)
			return "late", nil
		})
		if !errors.Is(err, context.DeadlineExceeded) {
			t.Errorf("error = %v, want context.DeadlineExceeded", err)
		}
		if waited := time.Since(start); waited != time.Second {
			t.Errorf("returned after %v, want exactly the 1s timeout", waited)
		}
		time.Sleep(2 * time.Hour) // virtual time: let the late worker finish
	})
}

func TestFetchWithTimeout_ParentCancelWins(t *testing.T) {
	parent, cancel := context.WithCancel(t.Context())
	cancel()
	_, err := FetchWithTimeout(parent, time.Hour, func(ctx context.Context) (string, error) {
		<-ctx.Done()
		return "", ctx.Err()
	})
	if !errors.Is(err, context.Canceled) {
		t.Errorf("error = %v, want context.Canceled from the parent", err)
	}
}
