package review

import (
	"context"
	"errors"
	"io"
	"net/http"
	"strings"
	"testing"
)

type account struct {
	Name string `json:"name"`
}

type body struct {
	io.Reader
	read   int
	closed bool
}

func (b *body) Read(p []byte) (int, error) {
	n, err := b.Reader.Read(p)
	b.read += n
	return n, err
}

func (b *body) Close() error { b.closed = true; return nil }

type transport struct {
	status int
	body   *body
}

func (t transport) RoundTrip(r *http.Request) (*http.Response, error) {
	if err := r.Context().Err(); err != nil {
		return nil, err
	}
	return &http.Response{StatusCode: t.status, Status: http.StatusText(t.status), Body: t.body, Request: r}, nil
}

const url = "https://accounts.example/1"

func fetch(ctx context.Context, status int, r io.Reader) (account, *body, error) {
	b := &body{Reader: r}
	v, err := FetchJSON[account](ctx, &http.Client{Transport: transport{status, b}}, url)
	return v, b, err
}

func TestOK(t *testing.T) {
	v, b, err := fetch(t.Context(), 200, strings.NewReader(`{"name":"Savings"}`))
	if err != nil || v.Name != "Savings" {
		t.Fatalf("FetchJSON() = %+v, %v", v, err)
	}
	if !b.closed {
		t.Error("response body was not closed: the connection leaks")
	}
}

func TestUsesContext(t *testing.T) {
	ctx, cancel := context.WithCancel(t.Context())
	cancel()
	if _, _, err := fetch(ctx, 200, strings.NewReader(`{}`)); !errors.Is(err, context.Canceled) {
		t.Errorf("error with a cancelled context = %v, want context.Canceled", err)
	}
}

func TestStatusCodes(t *testing.T) {
	_, b, err := fetch(t.Context(), 404, strings.NewReader(`{"name":"nope"}`))
	if !errors.Is(err, ErrNotFound) {
		t.Errorf("404 error = %v, want ErrNotFound", err)
	}
	if !b.closed {
		t.Error("body was not closed after a 404")
	}
	if _, _, err := fetch(t.Context(), 500, strings.NewReader(`{"name":"oops"}`)); err == nil || errors.Is(err, ErrNotFound) {
		t.Errorf("500 error = %v, want an error that is not ErrNotFound", err)
	}
}

func TestBadJSON(t *testing.T) {
	_, _, err := fetch(t.Context(), 200, strings.NewReader(`<html>`))
	if err == nil {
		t.Fatal("invalid JSON must return an error")
	}
	if !strings.Contains(err.Error(), url) {
		t.Errorf("error %q does not say which url failed", err)
	}
}

type endless struct{}

func (endless) Read(p []byte) (int, error) {
	for i := range p {
		p[i] = 'a'
	}
	return len(p), nil
}

func TestHugeBodyIsLimited(t *testing.T) {
	limited := io.LimitReader(endless{}, 20<<20) // 20 MiB, so an unfixed version still finishes
	_, b, err := fetch(t.Context(), 200, io.MultiReader(strings.NewReader(`{"name":"`), limited))
	if err == nil {
		t.Error("a response over maxBody must return an error")
	}
	if b.read > 2*maxBody {
		t.Errorf("read %d bytes, want at most about %d", b.read, maxBody)
	}
}
