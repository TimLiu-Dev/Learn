package outbox

import (
	"context"
	"errors"
	"maps"
	"testing"
)

var errCrash = errors.New("crash")

type memBox struct {
	events    []Event
	published map[int64]bool
	failMark  int // MarkPublished fails this many times
}

func newBox() *memBox {
	return &memBox{published: map[int64]bool{}, events: []Event{{1, "a", 100}, {2, "a", -30}, {3, "b", 5}}}
}

func (m *memBox) Pending(_ context.Context, limit int) (out []Event, _ error) {
	for _, ev := range m.events {
		if !m.published[ev.ID] && len(out) < limit {
			out = append(out, ev)
		}
	}
	return out, nil
}

func (m *memBox) MarkPublished(_ context.Context, id int64) error {
	if m.failMark > 0 {
		m.failMark--
		return errCrash
	}
	m.published[id] = true
	return nil
}

type memStore struct {
	seen    map[int64]bool
	balance map[string]int64
	failAdd int
}

func newStore() *memStore { return &memStore{seen: map[int64]bool{}, balance: map[string]int64{}} }

func (s *memStore) InTx(_ context.Context, fn func(Tx) error) error {
	seen, balance := maps.Clone(s.seen), maps.Clone(s.balance)
	if err := fn(memTx{s}); err != nil {
		s.seen, s.balance = seen, balance // roll back
		return err
	}
	return nil
}

type memTx struct{ s *memStore }

func (t memTx) MarkSeen(_ context.Context, id int64) (bool, error) {
	first := !t.s.seen[id]
	t.s.seen[id] = true
	return first, nil
}

func (t memTx) AddBalance(_ context.Context, account string, cents int64) error {
	if t.s.failAdd > 0 {
		t.s.failAdd--
		return errCrash
	}
	t.s.balance[account] += cents
	return nil
}

func checkBalances(t *testing.T, s *memStore) {
	t.Helper()
	if s.balance["a"] != 70 || s.balance["b"] != 5 {
		t.Errorf("balances = %v, want a:70 b:5", s.balance)
	}
}

func TestRelay_PublishesInOrder(t *testing.T) {
	box := newBox()
	var got []int64
	pub := func(_ context.Context, ev Event) error { got = append(got, ev.ID); return nil }
	if n, err := RelayOnce(t.Context(), box, pub, 2); n != 2 || err != nil {
		t.Errorf("first RelayOnce = %d, %v; want 2, nil", n, err)
	}
	if n, err := RelayOnce(t.Context(), box, pub, 2); n != 1 || err != nil {
		t.Errorf("second RelayOnce = %d, %v; want 1, nil", n, err)
	}
	if len(got) != 3 || got[0] != 1 || got[1] != 2 || got[2] != 3 {
		t.Errorf("published %v, want [1 2 3]", got)
	}
}

func TestRelay_FailedPublishIsNotLostOrOvertaken(t *testing.T) {
	box := newBox()
	var got []int64
	down := true
	pub := func(_ context.Context, ev Event) error {
		if ev.ID == 2 && down {
			return errCrash
		}
		got = append(got, ev.ID)
		return nil
	}
	if n, err := RelayOnce(t.Context(), box, pub, 10); n != 1 || !errors.Is(err, errCrash) {
		t.Errorf("RelayOnce = %d, %v; want 1 and the publish error", n, err)
	}
	down = false
	_, _ = RelayOnce(t.Context(), box, pub, 10)
	if len(got) != 3 || got[1] != 2 || got[2] != 3 {
		t.Errorf("published %v, want [1 2 3]: event 3 must not overtake event 2", got)
	}
}

func TestEndToEnd_CrashAfterPublish(t *testing.T) {
	box, store := newBox(), newStore()
	box.failMark = 2 // the relay "crashes" twice after publishing and before marking
	deliveries := 0
	pub := func(ctx context.Context, ev Event) error { deliveries++; return Handle(ctx, store, ev) }
	for range 5 {
		_, _ = RelayOnce(t.Context(), box, pub, 10)
	}
	if deliveries != 5 {
		t.Errorf("deliveries = %d, want 5: three events and two repeats", deliveries)
	}
	checkBalances(t, store)
}

func TestHandle_FailureCanBeRetried(t *testing.T) {
	store := newStore()
	store.failAdd = 1
	ev := Event{1, "a", 100}
	if err := Handle(t.Context(), store, ev); !errors.Is(err, errCrash) {
		t.Fatalf("Handle() = %v, want the database error, so that the event is sent again", err)
	}
	for range 3 {
		if err := Handle(t.Context(), store, ev); err != nil {
			t.Fatalf("Handle() = %v, want nil, also for a repeat", err)
		}
	}
	if store.balance["a"] != 100 {
		t.Errorf("balance = %d, want 100", store.balance["a"])
	}
}
