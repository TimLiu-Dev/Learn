package api

import (
	"errors"
	"io"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

func TestCursor_RoundTrip(t *testing.T) {
	at := time.Date(2027, 3, 1, 12, 0, 0, 123456789, time.UTC)
	c := EncodeCursor(at, 42)
	if c == "" || strings.ContainsAny(c, "+/=&? ") {
		t.Fatalf("cursor %q is empty or not URL-safe", c)
	}
	gotAt, gotID, err := DecodeCursor(c)
	if err != nil || !gotAt.Equal(at) || gotID != 42 {
		t.Fatalf("DecodeCursor = %v, %d, %v; want %v, 42, nil", gotAt, gotID, err, at)
	}
}

func TestCursor_Invalid(t *testing.T) {
	for _, s := range []string{"", "%%%", "aGVsbG8", "MTIzfA"} {
		if _, _, err := DecodeCursor(s); !errors.Is(err, ErrBadCursor) {
			t.Errorf("DecodeCursor(%q) error = %v, want ErrBadCursor", s, err)
		}
	}
}

func send(h http.Handler, key, body string) *httptest.ResponseRecorder {
	r := httptest.NewRequest("POST", "/transfers", strings.NewReader(body))
	if key != "" {
		r.Header.Set("Idempotency-Key", key)
	}
	w := httptest.NewRecorder()
	h.ServeHTTP(w, r)
	return w
}

func TestIdempotent_RunsOnceAndReplays(t *testing.T) {
	calls := 0
	h := new(Idempotency).Wrap(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		calls++
		b, _ := io.ReadAll(r.Body)
		w.Header().Set("Location", "/payments/1")
		w.WriteHeader(http.StatusCreated)
		_, _ = w.Write(append([]byte("paid "), b...))
	}))
	for n := range 3 {
		w := send(h, "k1", "500")
		if w.Code != http.StatusCreated || w.Body.String() != "paid 500" {
			t.Errorf("request %d = %d %q, want 201 \"paid 500\"", n+1, w.Code, w.Body)
		}
		if w.Header().Get("Location") != "/payments/1" {
			t.Errorf("request %d lost the headers that the handler set", n+1)
		}
	}
	if calls != 1 {
		t.Errorf("handler ran %d times, want 1", calls)
	}
	send(h, "k2", "500")
	if calls != 2 {
		t.Errorf("a different key must run the handler")
	}
}

func TestIdempotent_Rejections(t *testing.T) {
	h := new(Idempotency).Wrap(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {}))
	if got := send(h, "", "500").Code; got != http.StatusBadRequest {
		t.Errorf("missing key = %d, want 400", got)
	}
	send(h, "k", "500")
	if got := send(h, "k", "999").Code; got != http.StatusUnprocessableEntity {
		t.Errorf("same key, different body = %d, want 422", got)
	}
}

func TestIdempotent_ServerErrorCanBeRetried(t *testing.T) {
	calls := 0
	h := new(Idempotency).Wrap(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if calls++; calls == 1 {
			w.WriteHeader(http.StatusInternalServerError)
		}
	}))
	if a, b := send(h, "k", "x").Code, send(h, "k", "x").Code; a != 500 || b != 200 {
		t.Errorf("codes = %d, %d; want 500, then 200 from a second attempt", a, b)
	}
}

func TestIdempotent_ConcurrentRequestGets409(t *testing.T) {
	started, release := make(chan struct{}), make(chan struct{})
	h := new(Idempotency).Wrap(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		close(started)
		<-release
	}))
	first := make(chan int, 1)
	go func() { first <- send(h, "k", "x").Code }()
	<-started
	second := make(chan int, 1)
	go func() {
		defer func() { _ = recover() }() // an unfinished Wrap would close started twice
		second <- send(h, "k", "x").Code
	}()
	select {
	case got := <-second:
		if got != http.StatusConflict {
			t.Errorf("second request while the first runs = %d, want 409", got)
		}
	case <-time.After(2 * time.Second):
		t.Error("second request was blocked or crashed; want an immediate 409")
	}
	close(release)
	if got := <-first; got != 200 {
		t.Errorf("first request = %d, want 200", got)
	}
}
