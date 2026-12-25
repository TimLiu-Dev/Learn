package sqlclinux

import (
	"context"
	"errors"
	"strconv"
	"strings"
)

var ErrNotFound = errors.New("account not found")

type AccountRow struct {
	ID      int64
	Balance int64
}

// Row and DBTX have the same shape as pgx.Row and the DBTX interface that sqlc
// generates for pgx, so this code looks like what you will read at work.
type Row interface {
	Scan(dest ...any) error
}

type DBTX interface {
	QueryRow(ctx context.Context, sql string, args ...any) Row
}

type Queries struct {
	db DBTX
}

func NewQueries(db DBTX) *Queries {
	return &Queries{db: db}
}

const getAccountByID = `SELECT id, balance FROM accounts WHERE id = $1`

// GetAccountByID is what sqlc would generate from the query above.
func (q *Queries) GetAccountByID(ctx context.Context, id int64) (AccountRow, error) {
	// TODO: row := q.db.QueryRow(ctx, getAccountByID, id)
	// then Scan into &a.ID and &a.Balance, in SELECT column order, and return the error.
	return AccountRow{}, ErrNotFound
}

// ParseCgroupMaxCores parses Linux cgroups v2 cpu.max content (e.g. "200000 100000" -> 2.0 cores, "max 100000" -> 0 meaning unlimited).
func ParseCgroupMaxCores(cpuMax string) (float64, error) {
	// TODO: Parse "<quota> <period>". Return 0, nil if quota == "max".
	_ = strconv.ParseFloat
	_ = strings.Fields
	return 0, errors.New("not implemented")
}
