package canary

import "time"

type Stats struct {
	Requests int
	Errors   int
	P99      time.Duration
}

type Policy struct {
	MinRequests      int     // below this, the canary numbers prove nothing
	MaxErrorIncrease float64 // 0.01 allows one percentage point more errors than stable
	MaxSlowdown      float64 // 1.5 allows a p99 of 1.5 times stable
	HardErrors       int     // this many canary errors: roll back at once, without waiting
}

type Decision string

const (
	Wait     Decision = "wait"
	Promote  Decision = "promote"
	Rollback Decision = "rollback"
)

// Decide judges the canary, in this order:
//
//  1. HardErrors or more errors: Rollback
//  2. fewer than MinRequests: Wait
//  3. error rate above stable's by more than MaxErrorIncrease: Rollback
//  4. P99 above stable's times MaxSlowdown: Rollback, but only if stable has requests
//  5. otherwise: Promote
//
// The error rate of a version without requests is 0.
func Decide(stable, canary Stats, p Policy) Decision {
	// TODO
	return Promote
}

// NextWeight returns the first step above current, or 100 if there is none.
// Steps are ascending, for example 5, 25, 50. After a Rollback the weight is 0, and
// while waiting it does not change.
func NextWeight(steps []int, current int, d Decision) int {
	// TODO
	return 100
}
