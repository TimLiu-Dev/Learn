package gateway

import (
	"context"
	"errors"
	"fmt"
	"sync"
	"sync/atomic"
	"testing"
	"testing/synctest"
	"time"
)

func model(name string, used int, err error) Model {
	return func(context.Context, string, int) (string, int, error) {
		if err != nil {
			return "", 0, err
		}
		return name, used, nil
	}
}

func TestComplete_SettlesRealUsage(t *testing.T) {
	g := &Gateway{Main: model("main", 30, nil), Limit: 1000}
	if a, err := g.Complete(t.Context(), "ann", "hi", 500); a != "main" || err != nil {
		t.Fatalf("Complete() = %q, %v", a, err)
	}
	if got := g.Spent("ann"); got != 30 {
		t.Errorf("Spent = %d, want 30: unused tokens go back", got)
	}
	if got := g.Spent("bob"); got != 0 {
		t.Errorf("bob spent %d, want 0", got)
	}
}

func TestComplete_Budget(t *testing.T) {
	calls := 0
	g := &Gateway{Limit: 100, Main: func(context.Context, string, int) (string, int, error) { calls++; return "ok", 60, nil }}
	if _, err := g.Complete(t.Context(), "ann", "hi", 100); err != nil {
		t.Fatalf("a request for exactly the whole budget: %v", err)
	}
	if _, err := g.Complete(t.Context(), "ann", "hi", 41); !errors.Is(err, ErrBudget) || calls != 1 {
		t.Errorf("over budget: err = %v, calls = %d; want ErrBudget and no second call", err, calls)
	}
	if got := g.Spent("ann"); got != 60 {
		t.Errorf("Spent = %d, want 60: a refused request costs nothing", got)
	}
	if _, err := g.Complete(t.Context(), "bob", "hi", 100); err != nil {
		t.Errorf("another customer must have an own budget: %v", err)
	}
}

func TestComplete_Fallback(t *testing.T) {
	busy := fmt.Errorf("status 529: %w", ErrOverloaded)
	invalid := errors.New("status 400")
	tests := []struct {
		name         string
		main, backup Model
		want         string
		wantErr      error
		wantSpent    int
	}{
		{"overloaded uses the backup", model("", 0, busy), model("backup", 7, nil), "backup", nil, 7},
		{"a bad request is not repeated", model("", 0, invalid), model("backup", 7, nil), "", invalid, 0},
		{"both overloaded", model("", 0, busy), model("", 0, busy), "", ErrOverloaded, 0},
		{"no backup configured", model("", 0, busy), nil, "", ErrOverloaded, 0},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			g := &Gateway{Main: tc.main, Backup: tc.backup, Limit: 100}
			got, err := g.Complete(t.Context(), "ann", "hi", 50)
			if got != tc.want || !errors.Is(err, tc.wantErr) {
				t.Errorf("Complete() = %q, %v; want %q, %v", got, err, tc.want, tc.wantErr)
			}
			if s := g.Spent("ann"); s != tc.wantSpent {
				t.Errorf("Spent = %d, want %d", s, tc.wantSpent)
			}
		})
	}
}

func TestComplete_ParallelRequestsCannotOverspend(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		g := &Gateway{Limit: 500, Main: func(_ context.Context, _ string, max int) (string, int, error) {
			time.Sleep(time.Second)
			return "ok", max, nil
		}}
		start := time.Now()
		var ok, refused atomic.Int64
		var wg sync.WaitGroup
		for range 20 {
			wg.Go(func() {
				switch _, err := g.Complete(t.Context(), "ann", "hi", 100); {
				case err == nil:
					ok.Add(1)
				case errors.Is(err, ErrBudget):
					refused.Add(1)
				}
			})
		}
		wg.Wait()
		if ok.Load() != 5 || refused.Load() != 15 || g.Spent("ann") != 500 {
			t.Errorf("answered %d, refused %d, spent %d; want 5, 15, 500", ok.Load(), refused.Load(), g.Spent("ann"))
		}
		if d := time.Since(start); d != time.Second {
			t.Errorf("20 requests took %v, want 1s: do not hold the lock during the call", d)
		}
	})
}
