package api

import (
	"errors"
	"net/http"
	"sync"
	"time"
)

var ErrBadCursor = errors.New("invalid cursor")

// EncodeCursor returns an opaque, URL-safe string for the last row of a page.
func EncodeCursor(createdAt time.Time, id int64) string {
	// TODO: join both values, then base64.RawURLEncoding. Keep nanosecond precision.
	return ""
}

// DecodeCursor reverses EncodeCursor and returns ErrBadCursor for anything else.
func DecodeCursor(s string) (time.Time, int64, error) {
	// TODO
	return time.Time{}, 0, nil
}

// saved is one request. finished is false while the first request is still running.
type saved struct {
	body     string
	finished bool
	status   int
	header   http.Header
	response []byte
}

type Idempotency struct {
	mu   sync.Mutex
	seen map[string]*saved
}

// Wrap makes next safe to repeat for requests with the same Idempotency-Key header.
//
//	no key                 -> 400
//	same key, other body   -> 422
//	same key, still running -> 409
//	same key, finished     -> replay status, headers and body, without calling next
//	next answered 5xx      -> forget the key, so the client can try again
func (i *Idempotency) Wrap(next http.Handler) http.Handler {
	// TODO: read the body, put a fresh reader back into r.Body for next,
	// and capture the response with httptest.NewRecorder().
	return next
}
