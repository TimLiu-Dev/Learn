package txn

import "context"

const maxAttempts = 3

// Tx and DB have the shape of pgx.Tx and pgxpool.Pool, reduced to what this lab needs.
type Tx interface {
	Commit(ctx context.Context) error
	Rollback(ctx context.Context) error
}

type DB interface {
	Begin(ctx context.Context) (Tx, error)
}

// LockOrder returns the ids sorted ascending without duplicates. It must not change ids.
func LockOrder(ids ...int64) []int64 {
	// TODO: copy, sort, remove duplicates (package slices does all three).
	return ids
}

// retryable reports whether err, or an error it wraps, has SQLSTATE 40001 or 40P01.
// *pgconn.PgError has the method SQLState() string.
func retryable(err error) bool {
	// TODO: look through wrapped errors for one with SQLState().
	return false
}

// InTx runs fn in a transaction and commits, or rolls back if fn fails.
// Serialization failures and deadlocks restart the whole transaction, maxAttempts in total.
// Note that Commit itself can return a serialization failure.
// Call Rollback after every attempt that did not commit: also after a failed Commit,
// and also when ctx is already cancelled.
func InTx(ctx context.Context, db DB, fn func(Tx) error) error {
	// TODO
	return nil
}
