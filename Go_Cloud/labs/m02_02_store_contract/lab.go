package contract

import "errors"

var (
	ErrNotFound  = errors.New("account not found")
	ErrDuplicate = errors.New("account already exists")
	ErrFunds     = errors.New("insufficient funds")
)

// Store promises:
//   - Create fails with ErrDuplicate if the id exists, and keeps the old balance.
//   - Balance fails with ErrNotFound for an unknown id.
//   - Withdraw fails with ErrFunds when cents is more than the balance, and changes nothing.
//     Withdrawing the exact balance is allowed.
//   - Accounts do not affect each other.
type Store interface {
	Create(id string, cents int64) error
	Balance(id string) (int64, error)
	Withdraw(id string, cents int64) error
}

// CheckStore returns an error for the first broken promise, or nil if s keeps them all.
// Call newStore for a fresh, empty store.
func CheckStore(newStore func() Store) error {
	// TODO: call the methods and compare the results with the promises above.
	return nil
}
