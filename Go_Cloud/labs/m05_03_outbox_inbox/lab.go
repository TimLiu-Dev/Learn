package outbox

import "context"

type Event struct {
	ID      int64
	Account string
	Cents   int64
}

type Outbox interface {
	Pending(ctx context.Context, limit int) ([]Event, error) // the oldest first
	MarkPublished(ctx context.Context, id int64) error
}

type Publisher func(ctx context.Context, ev Event) error

// RelayOnce publishes up to limit pending events in order, marks each one after it was
// published, and returns how many it finished. It stops at the first error, because later
// events must not overtake the failed one.
func RelayOnce(ctx context.Context, box Outbox, publish Publisher, limit int) (int, error) {
	// TODO: what happens if you mark first and the publish then fails?
	return 0, nil
}

// Tx is the consumer's database transaction.
type Tx interface {
	// MarkSeen records the event id. first is false if it was recorded before.
	MarkSeen(ctx context.Context, id int64) (first bool, err error)
	AddBalance(ctx context.Context, account string, cents int64) error
}

type Store interface {
	// InTx commits if fn returns nil. Otherwise nothing that fn did is kept.
	InTx(ctx context.Context, fn func(Tx) error) error
}

// Handle applies ev to the balance exactly once, however often it is delivered.
func Handle(ctx context.Context, s Store, ev Event) error {
	// TODO: both writes belong in one transaction.
	return nil
}
