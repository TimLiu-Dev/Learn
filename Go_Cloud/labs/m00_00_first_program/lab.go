package firstprogram

// Reachable reports whether an HTTP status code is a success (200 through 299).
func Reachable(status int) bool {
	// TODO: Return true only for 200..299.
	return false
}

// Summarize counts healthy and failing status codes with one for-range loop.
func Summarize(statuses []int) (healthy, failing int) {
	// TODO: Loop with `for _, s := range statuses` and call Reachable.
	return 0, 0
}

// Label returns "ok" for 2xx, "client error" for 4xx, "server error" for 5xx
// and "other" for everything else. Go's switch needs no break and no fallthrough.
func Label(status int) string {
	// TODO: Use a tagless switch: switch { case Reachable(status): ... }
	return ""
}
