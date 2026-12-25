package worker

import (
	"context"
	"errors"
	"slices"
	"strings"
	"testing"
	"testing/synctest"
	"time"
)

// fakeQueue returns its batches one by one, then waits like an empty queue.
type fakeQueue struct {
	batches  [][]Message
	err      error // returned by every Receive if set
	receives int
	deleted  []string
}

func (q *fakeQueue) Receive(ctx context.Context) ([]Message, error) {
	q.receives++
	if q.err != nil {
		return nil, q.err
	}
	if len(q.batches) > 0 {
		b := q.batches[0]
		q.batches = q.batches[1:]
		return b, nil
	}
	select {
	case <-ctx.Done():
		return nil, ctx.Err()
	case <-time.After(20 * time.Second):
		return nil, nil
	}
}

func (q *fakeQueue) Delete(ctx context.Context, receipt string) error {
	if err := ctx.Err(); err != nil {
		return err
	}
	q.deleted = append(q.deleted, receipt)
	return nil
}

func event(keys ...string) string {
	var records []string
	for _, k := range keys {
		records = append(records, `{"eventName":"ObjectCreated:Put","s3":{"bucket":{"name":"b"},"object":{"key":"`+k+`","size":3}}}`)
	}
	return `{"Records":[` + strings.Join(records, ",") + `]}`
}

const testEvent = `{"Service":"Amazon S3","Event":"s3:TestEvent","Bucket":"b"}`

func TestObjectKeys(t *testing.T) {
	tests := map[string]struct {
		body string
		want []string
	}{
		"one":         {event("uploads/ann/a.csv"), []string{"uploads/ann/a.csv"}},
		"url-encoded": {event("uploads/ann/red+flower%281%29.csv"), []string{"uploads/ann/red flower(1).csv"}},
		"two":         {event("a", "b"), []string{"a", "b"}},
		"test event":  {testEvent, nil},
	}
	for name, tt := range tests {
		if got, err := ObjectKeys(tt.body); err != nil || !slices.Equal(got, tt.want) {
			t.Errorf("%s: ObjectKeys() = %q, %v; want %q", name, got, err, tt.want)
		}
	}
	if _, err := ObjectKeys("not json"); err == nil {
		t.Error("invalid JSON: want an error")
	}
}

// runFor runs the worker for d of fake time, then checks that it stops at once.
func runFor(t *testing.T, d time.Duration, q Queue, handle func(context.Context, string) error) {
	t.Helper()
	ctx, cancel := context.WithCancel(t.Context())
	done := make(chan struct{})
	go func() { defer close(done); Run(ctx, q, handle) }()
	time.Sleep(d)
	synctest.Wait()
	select {
	case <-done:
		t.Error("Run returned before the shutdown")
	default:
	}
	cancel()
	synctest.Wait()
	select {
	case <-done:
	default:
		t.Error("an idle worker must stop at once when ctx is cancelled")
		<-done
	}
}

func TestRun_DeletesOnlyWhatSucceeded(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		q := &fakeQueue{batches: [][]Message{
			{{event("good1"), "r1"}, {event("bad"), "r2"}, {"not json", "r3"}, {event("good2", "bad"), "r4"}},
			{{testEvent, "r5"}, {event("good3", "good4"), "r6"}},
		}}
		var handled []string
		runFor(t, time.Minute, q, func(_ context.Context, key string) error {
			if key == "good1" && len(q.deleted) > 0 {
				t.Error("deleted before the work was done")
			}
			if key == "bad" {
				return errors.New("bad file")
			}
			handled = append(handled, key)
			return nil
		})
		if want := []string{"r1", "r5", "r6"}; !slices.Equal(q.deleted, want) {
			t.Errorf("deleted = %q, want %q", q.deleted, want)
		}
		if want := []string{"good1", "good2", "good3", "good4"}; !slices.Equal(handled, want) {
			t.Errorf("handled = %q, want %q", handled, want)
		}
	})
}

func TestRun_WaitsAfterReceiveError(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		q := &fakeQueue{err: errors.New("no network")}
		ctx, cancel := context.WithTimeout(t.Context(), 9500*time.Millisecond)
		defer cancel()
		start := time.Now()
		time.AfterFunc(time.Hour, func() { panic("Run did not stop") })
		Run(ctx, &limited{q, t}, func(context.Context, string) error { return nil })
		if q.receives != 10 {
			t.Errorf("%d tries in 9.5 seconds, want 10", q.receives)
		}
		if d := time.Since(start); d != 9500*time.Millisecond {
			t.Errorf("Run returned after %v, want 9.5s: shutdown must interrupt the wait", d)
		}
	})
}

// limited stops a worker that calls Receive in a hot loop, so that the test cannot hang.
type limited struct {
	*fakeQueue
	t *testing.T
}

func (l *limited) Receive(ctx context.Context) ([]Message, error) {
	if l.receives > 100 {
		l.t.Fatal("Run retries without a pause")
	}
	return l.fakeQueue.Receive(ctx)
}

func TestRun_FinishesCurrentMessageOnShutdown(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		q := &fakeQueue{batches: [][]Message{{{event("first"), "r1"}, {event("second"), "r2"}}}}
		ctx, cancel := context.WithCancel(t.Context())
		defer cancel()
		time.AfterFunc(5*time.Second, cancel) // SIGTERM arrives in the middle of the work
		var handled []string
		done := make(chan struct{})
		go func() {
			defer close(done)
			Run(ctx, q, func(ctx context.Context, key string) error {
				handled = append(handled, key)
				select {
				case <-ctx.Done():
					return ctx.Err()
				case <-time.After(10 * time.Second):
					return nil
				}
			})
		}()
		select {
		case <-done:
		case <-time.After(time.Minute):
			t.Fatal("Run did not stop")
		}
		if !slices.Equal(handled, []string{"first"}) {
			t.Errorf("handled = %q, want only the first message", handled)
		}
		if !slices.Equal(q.deleted, []string{"r1"}) {
			t.Errorf("deleted = %q, want r1: finish the message in progress", q.deleted)
		}
	})
}

func TestRun_LimitsEachMessage(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		q := &fakeQueue{batches: [][]Message{{{event("slow"), "r1"}, {event("next"), "r2"}}}}
		start := time.Now()
		var took time.Duration
		runFor(t, time.Hour, q, func(ctx context.Context, key string) error {
			if key == "next" {
				return nil
			}
			select {
			case <-ctx.Done():
			case <-time.After(10 * time.Minute):
			}
			took = time.Since(start)
			return ctx.Err()
		})
		if took != 20*time.Second {
			t.Errorf("a stuck message was stopped after %v, want 20s", took)
		}
		if !slices.Equal(q.deleted, []string{"r2"}) {
			t.Errorf("deleted = %q, want r2 only", q.deleted)
		}
	})
}
