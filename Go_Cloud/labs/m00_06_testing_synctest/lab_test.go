package testingsynctest

import (
	"context"
	"errors"
	"sync"
	"testing"
	"testing/synctest"
	"time"
)

func TestSafeBag_ConcurrentRace(t *testing.T) {
	bag := NewSafeBag()
	var wg sync.WaitGroup
	for range 50 {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for range 100 {
				bag.Add("requests")
			}
		}()
	}
	wg.Wait()

	if got := bag.Get("requests"); got != 5000 {
		t.Fatalf("expected 5000, got %d", got)
	}
}

func correctBackoff(attempt int) time.Duration {
	delay := 100 * time.Millisecond
	for range attempt { // zero iterations when attempt <= 0
		if delay *= 2; delay >= 2*time.Second {
			return 2 * time.Second
		}
	}
	return delay
}

func TestBackoffCases_CatchBugs(t *testing.T) {
	cases := BackoffCases()
	if len(cases) == 0 {
		t.Fatal("BackoffCases() is empty: write the test table")
	}
	for _, tc := range cases {
		t.Run(tc.Name, func(t *testing.T) {
			if got := correctBackoff(tc.Attempt); got != tc.Want {
				t.Errorf("your row expects backoff(%d) = %v, but the contract says %v", tc.Attempt, tc.Want, got)
			}
		})
	}

	bugs := map[string]func(int) time.Duration{
		"never caps the delay": func(n int) time.Duration {
			return 100 * time.Millisecond << min(max(n, 0), 30)
		},
		"caps too early, at 1.6s": func(n int) time.Duration {
			return min(correctBackoff(n), 1600*time.Millisecond)
		},
		"starts at 200ms": func(n int) time.Duration {
			return min(2*correctBackoff(n), 2*time.Second)
		},
		"grows linearly": func(n int) time.Duration {
			return min(100*time.Millisecond*time.Duration(max(n, 0)+1), 2*time.Second)
		},
		"returns 0 for negative attempts": func(n int) time.Duration {
			if n < 0 {
				return 0
			}
			return correctBackoff(n)
		},
	}
	for bug, buggy := range bugs {
		caught := false
		for _, tc := range cases {
			caught = caught || buggy(tc.Attempt) != tc.Want
		}
		if !caught {
			t.Errorf("no row catches this bug: %s", bug)
		}
	}
}

func TestRetryAfterDelay_SynctestVirtualClock(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		ctx, cancel := context.WithTimeout(context.Background(), 2*time.Second)
		defer cancel()

		var err error
		done := make(chan struct{})
		go func() {
			err = RetryAfterDelay(ctx, 10*time.Second)
			close(done)
		}()

		// Advance virtualized bubble clock past the 2s context deadline instantly (0ms wall time!).
		time.Sleep(3 * time.Second)
		synctest.Wait()
		<-done

		if !errors.Is(err, context.DeadlineExceeded) {
			t.Fatalf("expected context.DeadlineExceeded, got %v", err)
		}
	})
}

func TestRetryAfterDelay_CompletesBeforeCancel(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		ctx := context.Background()
		var err error
		done := make(chan struct{})
		go func() {
			err = RetryAfterDelay(ctx, 5*time.Second)
			close(done)
		}()

		time.Sleep(5 * time.Second)
		synctest.Wait()
		<-done

		if err != nil {
			t.Fatalf("expected nil error after delay, got %v", err)
		}
	})
}
