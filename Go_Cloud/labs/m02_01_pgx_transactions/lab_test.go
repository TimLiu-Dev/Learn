package txn

import (
	"context"
	"errors"
	"fmt"
	"slices"
	"testing"
)

type pgErr string

func (e pgErr) Error() string    { return "SQLSTATE " + string(e) }
func (e pgErr) SQLState() string { return string(e) }

type fakeTx struct {
	db   *fakeDB
	done bool
}

func (t *fakeTx) Commit(context.Context) error {
	if t.db.commitErrs > 0 {
		t.db.commitErrs--
		return pgErr("40001")
	}
	t.done = true
	t.db.commits++
	return nil
}

func (t *fakeTx) Rollback(ctx context.Context) error {
	if ctx.Err() != nil {
		return ctx.Err() // a real rollback cannot be sent with a cancelled context
	}
	if !t.done {
		t.done = true
		t.db.rollbacks++
	}
	return nil
}

type fakeDB struct{ begins, commits, rollbacks, commitErrs int }

func (d *fakeDB) Begin(context.Context) (Tx, error) {
	d.begins++
	return &fakeTx{db: d}, nil
}

func (d *fakeDB) want(t *testing.T, begins, commits, rollbacks int) {
	t.Helper()
	if d.begins != begins || d.commits != commits || d.rollbacks != rollbacks {
		t.Errorf("begin/commit/rollback = %d/%d/%d, want %d/%d/%d",
			d.begins, d.commits, d.rollbacks, begins, commits, rollbacks)
	}
}

func TestLockOrder(t *testing.T) {
	in := []int64{9, 2, 9, 5}
	if got := LockOrder(in...); !slices.Equal(got, []int64{2, 5, 9}) {
		t.Errorf("LockOrder(9, 2, 9, 5) = %v, want [2 5 9]", got)
	}
	if !slices.Equal(in, []int64{9, 2, 9, 5}) {
		t.Errorf("LockOrder changed the caller's slice to %v", in)
	}
}

func TestInTx_Commits(t *testing.T) {
	db := &fakeDB{}
	if err := InTx(t.Context(), db, func(Tx) error { return nil }); err != nil {
		t.Fatalf("InTx() = %v, want nil", err)
	}
	db.want(t, 1, 1, 0)
}

func TestInTx_RollsBackAndDoesNotRetryBusinessErrors(t *testing.T) {
	db, broke := &fakeDB{}, errors.New("insufficient funds")
	if err := InTx(t.Context(), db, func(Tx) error { return broke }); !errors.Is(err, broke) {
		t.Fatalf("InTx() = %v, want %v", err, broke)
	}
	db.want(t, 1, 0, 1)
}

func TestInTx_DoesNotRetryUniqueViolation(t *testing.T) {
	db := &fakeDB{}
	_ = InTx(t.Context(), db, func(Tx) error { return pgErr("23505") })
	db.want(t, 1, 0, 1)
}

func TestInTx_RetriesDeadlock(t *testing.T) {
	db, calls := &fakeDB{}, 0
	err := InTx(t.Context(), db, func(Tx) error {
		if calls++; calls < 3 {
			return fmt.Errorf("update balances: %w", pgErr("40P01"))
		}
		return nil
	})
	if err != nil {
		t.Fatalf("InTx() = %v, want success on the third attempt", err)
	}
	db.want(t, 3, 1, 2)
}

func TestInTx_RetriesCommitFailure(t *testing.T) {
	db := &fakeDB{commitErrs: 1}
	if err := InTx(t.Context(), db, func(Tx) error { return nil }); err != nil {
		t.Fatalf("InTx() = %v, want nil: Commit can fail with 40001 too", err)
	}
	db.want(t, 2, 1, 1)
}

func TestInTx_GivesUp(t *testing.T) {
	db := &fakeDB{}
	err := InTx(t.Context(), db, func(Tx) error { return pgErr("40001") })
	if !errors.Is(err, pgErr("40001")) {
		t.Fatalf("InTx() = %v, want the last database error wrapped", err)
	}
	db.want(t, 3, 0, 3)
}

func TestInTx_RollsBackAfterCancel(t *testing.T) {
	db := &fakeDB{}
	ctx, cancel := context.WithCancel(t.Context())
	_ = InTx(ctx, db, func(Tx) error {
		cancel()
		return ctx.Err()
	})
	db.want(t, 1, 0, 1)
}
