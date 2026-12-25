package estimate

import "time"

// InFlight returns how many requests are in progress on average (Little's law).
func InFlight(perSecond float64, latency time.Duration) float64 {
	// TODO
	return 0
}

// Pods returns how many pods are needed if each one can handle perPod requests at the same
// time, plus spare pods for failures and deploys. Always round up.
func Pods(perSecond float64, latency time.Duration, perPod, spare int) int {
	// TODO
	return 0
}

// StorageGB returns gigabytes (1e9 bytes) for all rows kept during days, times copies.
func StorageGB(rowsPerDay, bytesPerRow int64, days, copies int) float64 {
	// TODO
	return 0
}

// Chain returns the availability of a request that needs ALL parts, for example 0.999 each.
func Chain(parts ...float64) float64 {
	// TODO
	return 0
}

// AnyOf returns the availability if ONE working part is enough and they fail independently.
func AnyOf(parts ...float64) float64 {
	// TODO
	return 0
}

// Downtime returns how long a system with this availability is down in 30 days.
func Downtime(availability float64) time.Duration {
	// TODO
	return 0
}
