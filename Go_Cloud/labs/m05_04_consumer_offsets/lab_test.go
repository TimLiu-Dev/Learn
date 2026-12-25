package consumer

import (
	"context"
	"errors"
	"fmt"
	"maps"
	"slices"
	"testing"
)

type run struct {
	handled, dead []string
	commit        map[int32]int64
}

// process handles values by name: "poison..." can never work, "down..." fails temporarily.
func process(t *testing.T, deadLetterErr error, records ...Record) run {
	t.Helper()
	var got run
	got.commit = ProcessBatch(t.Context(), records,
		func(_ context.Context, r Record) error {
			switch {
			case len(r.Value) >= 6 && r.Value[:6] == "poison":
				return fmt.Errorf("decode: %w", ErrPoison)
			case len(r.Value) >= 4 && r.Value[:4] == "down":
				return errors.New("database unavailable")
			}
			got.handled = append(got.handled, r.Value)
			return nil
		},
		func(_ context.Context, r Record) error {
			if deadLetterErr == nil {
				got.dead = append(got.dead, r.Value)
			}
			return deadLetterErr
		})
	return got
}

func check(t *testing.T, got run, handled, dead []string, commit map[int32]int64) {
	t.Helper()
	if !slices.Equal(got.handled, handled) {
		t.Errorf("handled = %v, want %v", got.handled, handled)
	}
	if !slices.Equal(got.dead, dead) {
		t.Errorf("dead letters = %v, want %v", got.dead, dead)
	}
	if !maps.Equal(got.commit, commit) {
		t.Errorf("commit = %v, want %v", got.commit, commit)
	}
}

func TestAllGood(t *testing.T) {
	got := process(t, nil, Record{0, 10, "a"}, Record{1, 70, "b"}, Record{0, 11, "c"})
	check(t, got, []string{"a", "b", "c"}, nil, map[int32]int64{0: 12, 1: 71})
}

func TestTemporaryFailureStopsOnlyItsPartition(t *testing.T) {
	got := process(t, nil, Record{0, 10, "a"}, Record{0, 11, "down"}, Record{1, 70, "b"},
		Record{0, 12, "must wait"}, Record{1, 71, "c"})
	check(t, got, []string{"a", "b", "c"}, nil, map[int32]int64{0: 11, 1: 72})
}

func TestFailureOnFirstRecordCommitsNothing(t *testing.T) {
	got := process(t, nil, Record{0, 10, "down"}, Record{0, 11, "must wait"})
	check(t, got, nil, nil, map[int32]int64{})
}

func TestPoisonGoesToDeadLetter(t *testing.T) {
	got := process(t, nil, Record{0, 10, "poison"}, Record{0, 11, "a"})
	check(t, got, []string{"a"}, []string{"poison"}, map[int32]int64{0: 12})
}

func TestFailingDeadLetterStopsThePartition(t *testing.T) {
	got := process(t, errors.New("broker down"), Record{0, 10, "a"}, Record{0, 11, "poison"}, Record{0, 12, "must wait"})
	check(t, got, []string{"a"}, nil, map[int32]int64{0: 11})
}

func TestCancelStopsStartingWork(t *testing.T) {
	ctx, cancel := context.WithCancel(t.Context())
	n := 0
	commit := ProcessBatch(ctx, []Record{{0, 1, "a"}, {0, 2, "b"}, {1, 1, "c"}},
		func(context.Context, Record) error { n++; cancel(); return nil },
		func(context.Context, Record) error { return nil })
	if n != 1 || !maps.Equal(commit, map[int32]int64{0: 2}) {
		t.Errorf("handled %d records and commit = %v; want 1 record and map[0:2]", n, commit)
	}
}
