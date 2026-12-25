package cache

import (
	"context"
	"errors"
	"sync"
	"sync/atomic"
	"testing"
	"testing/synctest"
	"time"
)

type fakeCache struct {
	mu   sync.Mutex
	m    map[string]string
	ttl  time.Duration
	down bool
}

func (f *fakeCache) Get(_ context.Context, key string) (string, error) {
	f.mu.Lock()
	defer f.mu.Unlock()
	if f.down {
		return "", errors.New("connection refused")
	}
	if v, ok := f.m[key]; ok {
		return v, nil
	}
	return "", ErrMiss
}

func (f *fakeCache) Set(_ context.Context, key, value string, ttl time.Duration) error {
	f.mu.Lock()
	defer f.mu.Unlock()
	if f.down {
		return errors.New("connection refused")
	}
	f.m[key], f.ttl = value, ttl
	return nil
}

func newLoader(loads *atomic.Int64, err error) (*Loader, *fakeCache) {
	fc := &fakeCache{m: map[string]string{}}
	return &Loader{Cache: fc, TTL: time.Minute, Load: func(_ context.Context, key string) (string, error) {
		loads.Add(1)
		time.Sleep(time.Second) // a slow query, on the virtual clock
		return "v-" + key, err
	}}, fc
}

func TestJitter(t *testing.T) {
	for _, tc := range []struct {
		r    float64
		want time.Duration
	}{{0, 90 * time.Second}, {0.5, 100 * time.Second}, {0.75, 105 * time.Second}} {
		if got := Jitter(100*time.Second, tc.r); (got - tc.want).Abs() > time.Millisecond {
			t.Errorf("Jitter(100s, %v) = %v, want %v", tc.r, got, tc.want)
		}
	}
}

func TestGet_StampedeLoadsOnce(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var loads atomic.Int64
		l, fc := newLoader(&loads, nil)
		var wg sync.WaitGroup
		for range 100 {
			wg.Go(func() {
				if v, err := l.Get(t.Context(), "a"); v != "v-a" || err != nil {
					t.Errorf("Get(a) = %q, %v", v, err)
				}
			})
		}
		wg.Wait()
		if n := loads.Load(); n != 1 {
			t.Fatalf("100 concurrent misses caused %d loads, want 1", n)
		}
		if fc.ttl < 54*time.Second || fc.ttl > 66*time.Second {
			t.Errorf("stored with ttl %v, want 1m plus or minus 10%%", fc.ttl)
		}
		if _, err := l.Get(t.Context(), "a"); err != nil || loads.Load() != 1 {
			t.Errorf("a cached key was loaded again")
		}
	})
}

func TestGet_DifferentKeysLoadInParallel(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var loads atomic.Int64
		l, _ := newLoader(&loads, nil)
		start := time.Now()
		var wg sync.WaitGroup
		for _, key := range []string{"a", "b", "c"} {
			wg.Go(func() { _, _ = l.Get(t.Context(), key) })
		}
		wg.Wait()
		if d := time.Since(start); d != time.Second {
			t.Errorf("three keys took %v, want 1s: do not hold the lock while loading", d)
		}
	})
}

func TestGet_ErrorsAreSharedButNotCached(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var loads atomic.Int64
		boom := errors.New("database down")
		l, fc := newLoader(&loads, boom)
		for range 2 {
			if _, err := l.Get(t.Context(), "a"); !errors.Is(err, boom) {
				t.Fatalf("Get() error = %v, want %v", err, boom)
			}
		}
		if loads.Load() != 2 || len(fc.m) != 0 {
			t.Errorf("loads = %d, cached = %v; an error must not be cached", loads.Load(), fc.m)
		}
	})
}

func TestGet_CacheDownStillWorks(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var loads atomic.Int64
		l, fc := newLoader(&loads, nil)
		fc.down = true
		if v, err := l.Get(t.Context(), "a"); v != "v-a" || err != nil {
			t.Errorf("Get() with a broken cache = %q, %v; want the loaded value", v, err)
		}
	})
}

func TestGet_WaiterCanLeave(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var loads atomic.Int64
		l, _ := newLoader(&loads, nil)
		go l.Get(t.Context(), "a")
		synctest.Wait()
		ctx, cancel := context.WithTimeout(t.Context(), 100*time.Millisecond)
		defer cancel()
		if _, err := l.Get(ctx, "a"); !errors.Is(err, context.DeadlineExceeded) {
			t.Errorf("waiter with a 100ms deadline got %v, want DeadlineExceeded", err)
		}
		time.Sleep(2 * time.Second)
	})
}
