package money

import (
	"errors"
	"strconv"
)

var ErrAmount = errors.New("invalid amount")

// ParseCents converts "12", "12.34" or "-0.05" into cents.
//
// Allowed: an optional "-", one or more digits, and optionally "." with exactly two digits.
// Everything else returns ErrAmount: "", ".5", "1.5", "1.234", "+1", " 1", "1e3", "1,000",
// and any amount that does not fit into int64.
func ParseCents(s string) (int64, error) {
	// TODO: this version is wrong. Try "1.15", "1e3" and "NaN".
	f, err := strconv.ParseFloat(s, 64)
	if err != nil {
		return 0, ErrAmount
	}
	return int64(f * 100), nil
}

// FormatCents is the exact reverse: 1234 -> "12.34", -5 -> "-0.05". It works for every int64.
func FormatCents(cents int64) string {
	// TODO
	return strconv.FormatInt(cents/100, 10)
}
