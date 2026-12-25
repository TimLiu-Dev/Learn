package sqlclinux

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"testing"
)

// stubDB stands in for a *pgxpool.Pool and doubles as the row it returns.
type stubDB struct {
	gotSQL  string
	gotArgs []any
	row     AccountRow
	err     error
}

func (s *stubDB) QueryRow(_ context.Context, sql string, args ...any) Row {
	s.gotSQL, s.gotArgs = sql, args
	return s
}

func (s *stubDB) Scan(dest ...any) error {
	if s.err != nil {
		return s.err
	}
	if len(dest) != 2 {
		return fmt.Errorf("query selects 2 columns, Scan got %d destinations", len(dest))
	}
	for i, v := range []int64{s.row.ID, s.row.Balance} {
		ptr, ok := dest[i].(*int64)
		if !ok {
			return fmt.Errorf("destination %d is %T, want *int64", i, dest[i])
		}
		*ptr = v
	}
	return nil
}

func TestQueries_ParameterizedSQL(t *testing.T) {
	want := AccountRow{ID: 7, Balance: 9000}
	db := &stubDB{row: want}
	got, err := NewQueries(db).GetAccountByID(t.Context(), 7)
	if err != nil {
		t.Fatalf("unexpected error: %v", err)
	}
	if got != want {
		t.Fatalf("GetAccountByID() = %+v, want %+v (scan in SELECT order)", got, want)
	}
	if !strings.Contains(db.gotSQL, "$1") || len(db.gotArgs) != 1 || db.gotArgs[0] != int64(7) {
		t.Fatalf("pass the id as a bound $1 parameter; got sql=%q args=%v", db.gotSQL, db.gotArgs)
	}
}

func TestQueries_ReturnsScanError(t *testing.T) {
	errNoRows := errors.New("no rows in result set")
	if _, err := NewQueries(&stubDB{err: errNoRows}).GetAccountByID(t.Context(), 7); !errors.Is(err, errNoRows) {
		t.Fatalf("error = %v, want the Scan error to be returned", err)
	}
}

func TestParseCgroupMaxCores(t *testing.T) {
	tests := []struct {
		raw     string
		want    float64
		wantErr bool
	}{
		{"200000 100000\n", 2.0, false},
		{"50000 100000\n", 0.5, false},
		{"max 100000\n", 0, false},
		{"invalid", 0, true},
	}

	for _, tc := range tests {
		got, err := ParseCgroupMaxCores(tc.raw)
		if (err != nil) != tc.wantErr {
			t.Fatalf("ParseCgroupMaxCores(%q) err=%v wantErr=%v", tc.raw, err, tc.wantErr)
		}
		if !tc.wantErr && got != tc.want {
			t.Fatalf("ParseCgroupMaxCores(%q) = %v, want %v", tc.raw, got, tc.want)
		}
	}
}
