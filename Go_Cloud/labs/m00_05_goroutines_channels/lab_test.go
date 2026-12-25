package goroutines

import (
	"context"
	"errors"
	"slices"
	"testing"
	"testing/synctest"
	"time"
)

// Each test runs in a synctest bubble: time is virtual, and a goroutine that is
// still blocked when the test ends fails the test as a leak.

func TestCheckAll_IsConcurrentAndOrdered(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		start := time.Now()
		got := CheckAll([]string{"up-1", "down", "up-2"}, func(url string) bool {
			time.Sleep(time.Second)
			return url != "down"
		})
		if want := []bool{true, false, true}; !slices.Equal(got, want) {
			t.Errorf("CheckAll() = %v, want %v", got, want)
		}
		if elapsed := time.Since(start); elapsed != time.Second {
			t.Errorf("three 1s checks took %v of virtual time, want 1s (run them concurrently)", elapsed)
		}
	})
}

func TestProduce(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		var got []int
		for v := range Produce(t.Context(), 4) {
			got = append(got, v)
		}
		if want := []int{1, 2, 3, 4}; !slices.Equal(got, want) {
			t.Errorf("Produce(4) sent %v, want %v", got, want)
		}
	})
}

func TestProduce_StopsOnCancel(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		ctx, cancel := context.WithCancel(t.Context())
		ch := Produce(ctx, 1_000_000)
		if v := <-ch; v != 1 {
			t.Errorf("first value = %d, want 1", v)
		}
		cancel()
		synctest.Wait()
		// The producer must have returned and closed the channel by now.
		if _, ok := <-ch; ok {
			t.Error("producer kept sending after cancel")
		}
	})
}

func TestFirst(t *testing.T) {
	synctest.Test(t, func(t *testing.T) {
		ch := make(chan int, 1)
		ch <- 7
		if v, err := First(t.Context(), ch); v != 7 || err != nil {
			t.Errorf("First() = (%d, %v), want (7, nil)", v, err)
		}

		closed := make(chan int)
		close(closed)
		if _, err := First(t.Context(), closed); !errors.Is(err, ErrClosed) {
			t.Errorf("First(closed) error = %v, want ErrClosed", err)
		}

		ctx, cancel := context.WithTimeout(t.Context(), time.Minute)
		defer cancel()
		if _, err := First(ctx, make(chan int)); !errors.Is(err, context.DeadlineExceeded) {
			t.Errorf("First(silent channel) error = %v, want DeadlineExceeded", err)
		}
	})
}
