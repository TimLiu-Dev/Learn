package limit

import (
	"net/http"
	"net/http/httptest"
	"sync"
	"sync/atomic"
	"testing"
	"testing/synctest"
	"time"
)

var t0 = time.Date(2027, 1, 1, 0, 0, 0, 0, time.UTC)

func take(l *Limiter, key string, now time.Time, n int) (allowed int) {
	for range n {
		if ok, _ := l.Allow(key, now); ok {
			allowed++
		}
	}
	return allowed
}

func TestAllow(t *testing.T) {
	l := &Limiter{Rate: 2, Burst: 5}
	steps := []struct {
		name string
		at   time.Duration
		want int
	}{
		{"a full bucket allows the burst", 0, 5},
		{"nothing is left", 0, 0},
		{"one second refills two", time.Second, 2},
		{"half a second refills one", 1500 * time.Millisecond, 1},
		{"an hour refills only up to the burst", time.Hour, 5},
	}
	for _, s := range steps {
		if got := take(l, "ann", t0.Add(s.at), 10); got != s.want {
			t.Errorf("%s: allowed %d of 10, want %d", s.name, got, s.want)
		}
	}
	if got := take(l, "bob", t0.Add(time.Hour), 10); got != 5 {
		t.Errorf("bob was allowed %d, want 5: customers must not share a bucket", got)
	}
}

func TestAllow_RetryAfter(t *testing.T) {
	l := &Limiter{Rate: 0.5, Burst: 1}
	l.Allow("ann", t0)
	ok, wait := l.Allow("ann", t0.Add(500*time.Millisecond))
	if ok || (wait-1500*time.Millisecond).Abs() > time.Millisecond {
		t.Errorf("Allow() = %v, %v; want false, 1.5s", ok, wait)
	}
	if ok, _ := l.Allow("ann", t0.Add(2001*time.Millisecond)); !ok {
		t.Error("the request must be allowed after waiting retryAfter")
	}
}

func TestAllow_Concurrent(t *testing.T) {
	l := &Limiter{Rate: 1, Burst: 50}
	var allowed atomic.Int64
	var wg sync.WaitGroup
	for range 20 {
		wg.Go(func() { allowed.Add(int64(take(l, "ann", t0, 10))) })
	}
	wg.Wait()
	if allowed.Load() != 50 {
		t.Errorf("200 concurrent requests: %d allowed, want 50", allowed.Load())
	}
}

func TestShed(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		h := Shed(3, http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) { time.Sleep(time.Second) }))
		var ok, busy atomic.Int64
		start := time.Now()
		var wg sync.WaitGroup
		for range 10 {
			wg.Go(func() {
				w := httptest.NewRecorder()
				h.ServeHTTP(w, httptest.NewRequest("GET", "/", nil))
				switch {
				case w.Code == 200:
					ok.Add(1)
				case w.Code == 503 && w.Header().Get("Retry-After") == "1" && time.Since(start) == 0:
					busy.Add(1)
				}
			})
		}
		wg.Wait()
		if ok.Load() != 3 || busy.Load() != 7 {
			t.Errorf("served = %d, refused at once with 503 and Retry-After = %d; want 3 and 7", ok.Load(), busy.Load())
		}
	})
}

func TestShed_PanicFreesThePlace(t *testing.T) {
	fail := true
	h := Shed(1, http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if fail {
			panic("bug in handler")
		}
	}))
	func() {
		defer func() { _ = recover() }()
		h.ServeHTTP(httptest.NewRecorder(), httptest.NewRequest("GET", "/", nil))
	}()
	fail = false
	w := httptest.NewRecorder()
	h.ServeHTTP(w, httptest.NewRequest("GET", "/", nil))
	if w.Code != 200 {
		t.Errorf("request after a panic = %d, want 200: release the place with defer", w.Code)
	}
}
