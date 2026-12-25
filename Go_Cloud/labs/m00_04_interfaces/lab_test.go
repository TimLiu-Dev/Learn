package interfaces

import (
	"bytes"
	"errors"
	"testing"
)

var errDown = errors.New("target down")

type brokenNotifier struct{}

func (brokenNotifier) Notify(string) error { return errDown }

func TestWriterNotifier(t *testing.T) {
	var buf bytes.Buffer
	if err := (WriterNotifier{Out: &buf}).Notify("deploy finished"); err != nil {
		t.Fatalf("Notify() error = %v", err)
	}
	if got, want := buf.String(), "deploy finished\n"; got != want {
		t.Errorf("wrote %q, want %q", got, want)
	}
}

func TestCountingNotifier(t *testing.T) {
	var buf bytes.Buffer
	ok := &CountingNotifier{Notifier: WriterNotifier{Out: &buf}}
	_ = ok.Notify("a")
	_ = ok.Notify("b")
	if ok.Sent != 2 || buf.String() != "a\nb\n" {
		t.Errorf("Sent = %d, wrote %q; want 2 and %q", ok.Sent, buf.String(), "a\nb\n")
	}

	bad := &CountingNotifier{Notifier: brokenNotifier{}}
	if err := bad.Notify("a"); !errors.Is(err, errDown) || bad.Sent != 0 {
		t.Errorf("failed send: err = %v, Sent = %d; want errDown and 0", err, bad.Sent)
	}
}

func TestBroadcast(t *testing.T) {
	var buf bytes.Buffer
	w := WriterNotifier{Out: &buf}
	if err := Broadcast("hi", w, w); err != nil || buf.String() != "hi\nhi\n" {
		t.Errorf("Broadcast() = %v, wrote %q; want nil and %q", err, buf.String(), "hi\nhi\n")
	}
	if err := Broadcast("hi", brokenNotifier{}); !errors.Is(err, errDown) {
		t.Errorf("Broadcast() = %v, want an error wrapping errDown", err)
	}
}

func TestFindNotifier_NilInterface(t *testing.T) {
	if n := FindNotifier(false, nil); n != nil {
		t.Errorf("FindNotifier(false) = %#v, want a nil interface (typed-nil bug)", n)
	}
	var buf bytes.Buffer
	if n := FindNotifier(true, &buf); n == nil {
		t.Error("FindNotifier(true) = nil, want a working Notifier")
	}
}
