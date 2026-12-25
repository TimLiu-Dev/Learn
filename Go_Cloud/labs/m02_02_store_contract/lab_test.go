package contract

import "testing"

type bug int

const (
	none bug = iota
	overwritesOnDuplicate
	missingReturnsZero
	withdrawsThenFails
	rejectsExactBalance
	sharedBalance
)

type memStore struct {
	bug bug
	m   map[string]int64
}

func (s *memStore) Create(id string, cents int64) error {
	if s.bug == sharedBalance {
		if s.m[id+"/exists"] == 1 {
			return ErrDuplicate
		}
		s.m[id+"/exists"] = 1
		s.m["shared"] = cents
		return nil
	}
	if _, ok := s.m[id]; ok {
		if s.bug == overwritesOnDuplicate {
			s.m[id] = cents
		}
		return ErrDuplicate
	}
	s.m[id] = cents
	return nil
}

func (s *memStore) Balance(id string) (int64, error) {
	if s.bug == sharedBalance && s.m[id+"/exists"] == 1 {
		return s.m["shared"], nil
	}
	b, ok := s.m[id]
	if !ok && s.bug != missingReturnsZero {
		return 0, ErrNotFound
	}
	return b, nil
}

func (s *memStore) Withdraw(id string, cents int64) error {
	if s.bug == sharedBalance {
		id = "shared"
	}
	if cents > s.m[id] || s.bug == rejectsExactBalance && cents == s.m[id] {
		if s.bug == withdrawsThenFails {
			s.m[id] -= cents
		}
		return ErrFunds
	}
	s.m[id] -= cents
	return nil
}

func storeWith(b bug) func() Store {
	return func() Store { return &memStore{bug: b, m: map[string]int64{}} }
}

func TestCheckStore_AcceptsCorrectStore(t *testing.T) {
	if err := CheckStore(storeWith(none)); err != nil {
		t.Fatalf("CheckStore rejected a correct store: %v", err)
	}
}

func TestCheckStore_CatchesBugs(t *testing.T) {
	for name, b := range map[string]bug{
		"duplicate Create overwrites the balance": overwritesOnDuplicate,
		"unknown account reports a balance of 0":  missingReturnsZero,
		"rejected Withdraw still takes the money": withdrawsThenFails,
		"exact balance cannot be withdrawn":       rejectsExactBalance,
		"all accounts share one balance":          sharedBalance,
	} {
		t.Run(name, func(t *testing.T) {
			if CheckStore(storeWith(b)) == nil {
				t.Error("CheckStore accepted this broken store")
			}
		})
	}
}
