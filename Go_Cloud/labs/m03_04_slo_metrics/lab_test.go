package slo

import (
	"math"
	"net/http"
	"net/http/httptest"
	"testing"
	"testing/synctest"
	"time"
)

func TestInstrument(t *testing.T) {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /accounts/{id}", func(w http.ResponseWriter, r *http.Request) {
		time.Sleep(30 * time.Millisecond)
		if r.PathValue("id") == "0" {
			w.WriteHeader(http.StatusBadGateway)
			return
		}
		_, _ = w.Write([]byte("ok")) // no WriteHeader: 200
	})
	tests := []struct {
		path string
		want Observation
		code int
	}{
		{"/accounts/41", Observation{"GET /accounts/{id}", "2xx", 30 * time.Millisecond}, 200},
		{"/accounts/42", Observation{"GET /accounts/{id}", "2xx", 30 * time.Millisecond}, 200},
		{"/accounts/0", Observation{"GET /accounts/{id}", "5xx", 30 * time.Millisecond}, 502},
		{"/wp-admin/setup.php", Observation{"unmatched", "4xx", 0}, 404},
	}
	for _, tc := range tests {
		t.Run(tc.path, func(t *testing.T) {
			synctest.Test(t, func(t *testing.T) {
				var got []Observation
				h := Instrument(func(o Observation) { got = append(got, o) }, mux)
				w := httptest.NewRecorder()
				h.ServeHTTP(w, httptest.NewRequest("GET", tc.path, nil))
				if len(got) != 1 || got[0] != tc.want {
					t.Errorf("observed %+v, want one %+v", got, tc.want)
				}
				if w.Code != tc.code {
					t.Errorf("client received %d, want %d", w.Code, tc.code)
				}
			})
		})
	}
}

func TestInstrument_KeepsFlushWorking(t *testing.T) {
	h := Instrument(func(Observation) {}, http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if err := http.NewResponseController(w).Flush(); err != nil {
			t.Errorf("Flush() = %v: give the wrapper an Unwrap method, or streaming breaks", err)
		}
	}))
	w := httptest.NewRecorder()
	h.ServeHTTP(w, httptest.NewRequest("GET", "/", nil))
	if !w.Flushed {
		t.Error("the response was not flushed")
	}
}

func TestBudgetLeft(t *testing.T) {
	tests := []struct {
		total, failed int64
		want          float64
	}{{0, 0, 1}, {1_000_000, 0, 1}, {1_000_000, 250, 0.75}, {1_000_000, 1000, 0}, {1_000_000, 3000, -2}}
	for _, tc := range tests {
		if got := BudgetLeft(0.999, tc.total, tc.failed); math.Abs(got-tc.want) > 1e-6 {
			t.Errorf("BudgetLeft(0.999, %d, %d) = %v, want %v", tc.total, tc.failed, got, tc.want)
		}
	}
}

func TestShouldPage(t *testing.T) {
	tests := []struct {
		name        string
		long, short float64
		want        bool
	}{
		{"both burn fast", 0.02, 0.03, true},
		{"already recovered", 0.02, 0.0001, false},
		{"only a short spike", 0.001, 0.05, false},
		{"slow burn", 0.002, 0.002, false},
	}
	for _, tc := range tests {
		if got := ShouldPage(0.999, 14.4, tc.long, tc.short); got != tc.want {
			t.Errorf("%s: ShouldPage(%v, %v) = %v, want %v", tc.name, tc.long, tc.short, got, tc.want)
		}
	}
}
