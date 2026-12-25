package money

import (
	"errors"
	"math"
	"testing"
)

func TestParseCents(t *testing.T) {
	for s, want := range map[string]int64{
		"0": 0, "12": 1200, "12.34": 1234, "0.05": 5, "-0.05": -5, "-12.34": -1234,
		"1.15": 115, "4.35": 435, "007.00": 700,
		"92233720368547758.07":  math.MaxInt64,
		"-92233720368547758.08": math.MinInt64,
	} {
		if got, err := ParseCents(s); err != nil || got != want {
			t.Errorf("ParseCents(%q) = %d, %v; want %d", s, got, err, want)
		}
	}
}

func TestParseCents_Invalid(t *testing.T) {
	for _, s := range []string{
		"", "-", ".", ".50", "1.", "1.5", "1.234", "1.2.3", "+1", " 1", "1 ", "--1", "1.-5",
		"1e3", "NaN", "Inf", "0x10", "1_000", "1,000", "\u0661", "92233720368547758.08",
	} {
		if got, err := ParseCents(s); !errors.Is(err, ErrAmount) {
			t.Errorf("ParseCents(%q) = %d, %v; want ErrAmount", s, got, err)
		}
	}
}

func TestFormatCents(t *testing.T) {
	for cents, want := range map[int64]string{
		0: "0.00", 5: "0.05", -5: "-0.05", 50: "0.50", 1234: "12.34", -1234: "-12.34",
		math.MaxInt64: "92233720368547758.07", math.MinInt64: "-92233720368547758.08",
	} {
		if got := FormatCents(cents); got != want {
			t.Errorf("FormatCents(%d) = %q, want %q", cents, got, want)
		}
	}
}

func FuzzParseCents(f *testing.F) {
	for _, s := range []string{"12.34", "-0.05", "7", "1e3", ""} {
		f.Add(s)
	}
	f.Fuzz(func(t *testing.T, s string) {
		cents, err := ParseCents(s)
		if err != nil {
			return
		}
		if again, err := ParseCents(FormatCents(cents)); err != nil || again != cents {
			t.Errorf("%q -> %d -> %q -> %d, %v", s, cents, FormatCents(cents), again, err)
		}
	})
}

func FuzzFormatCents(f *testing.F) {
	f.Add(int64(0))
	f.Add(int64(math.MinInt64))
	f.Fuzz(func(t *testing.T, cents int64) {
		if got, err := ParseCents(FormatCents(cents)); err != nil || got != cents {
			t.Errorf("%d -> %q -> %d, %v", cents, FormatCents(cents), got, err)
		}
	})
}
