package slo

import (
	"net/http"
	"time"
)

// Observation is what one request adds to the metrics.
type Observation struct {
	Route  string // the route pattern, for example "GET /accounts/{id}"
	Status string // "2xx", "4xx", "5xx"...
	Took   time.Duration
}

// Instrument calls observe once per request, after next has answered.
// Requests that match no route must use the Route "unmatched", never the raw path.
// A handler that never calls WriteHeader has answered 200.
func Instrument(observe func(Observation), next http.Handler) http.Handler {
	// TODO: wrap w to remember the status code. r.Pattern is filled in by the mux.
	return next
}

// BudgetLeft returns the unused share of the error budget: 1 is untouched, 0 is used up,
// and negative means the SLO is broken. slo is for example 0.999. No traffic returns 1.
func BudgetLeft(slo float64, total, failed int64) float64 {
	// TODO
	return 0
}

// ShouldPage reports whether BOTH windows burn the budget faster than threshold.
// Burn rate = error rate / allowed error rate.
func ShouldPage(slo, threshold, longErrorRate, shortErrorRate float64) bool {
	// TODO
	return false
}
