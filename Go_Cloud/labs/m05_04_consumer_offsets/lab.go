package consumer

import (
	"context"
	"errors"
)

// ErrPoison marks a message that can never be processed.
var ErrPoison = errors.New("poison message")

type Record struct {
	Partition int32
	Offset    int64
	Value     string
}

type Handler func(ctx context.Context, r Record) error

// ProcessBatch handles the records in order and returns the offset to commit for each
// partition: the offset AFTER the last finished record. Partitions without a finished
// record are not in the map.
//
//   - handle returns nil: finished
//   - handle returns ErrPoison: pass the record to deadLetter; finished if that succeeds
//   - any other error, or a failing deadLetter: stop THIS partition, and skip its later
//     records, so that nothing overtakes the failed one. Other partitions continue.
//   - ctx is cancelled: do not start any more records
func ProcessBatch(ctx context.Context, records []Record, handle, deadLetter Handler) map[int32]int64 {
	// TODO
	return nil
}
