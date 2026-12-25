package interfaces

import (
	"fmt"
	"io"
)

// Notifier is a one-method interface. Any type with this method satisfies it;
// there is no `implements` keyword.
type Notifier interface {
	Notify(message string) error
}

// WriterNotifier sends each message as one line to any io.Writer:
// a file, an HTTP response, or a bytes.Buffer in a test.
type WriterNotifier struct {
	Out io.Writer
}

func (n WriterNotifier) Notify(message string) error {
	// TODO: Write message plus "\n" to n.Out and return the write error.
	_ = fmt.Fprintln
	return nil
}

// CountingNotifier embeds another Notifier and counts successful sends.
type CountingNotifier struct {
	Notifier
	Sent int
}

func (c *CountingNotifier) Notify(message string) error {
	// TODO: Delegate to c.Notifier.Notify; increment c.Sent only when it succeeds.
	return nil
}

// Broadcast sends message to every notifier and returns the first error.
func Broadcast(message string, targets ...Notifier) error {
	// TODO: Loop over targets; wrap a failure with fmt.Errorf("broadcast: %w", err).
	return nil
}

// FindNotifier must return a nil interface when enabled is false.
// Returning a nil *CountingNotifier here would produce a NON-nil Notifier.
func FindNotifier(enabled bool, out io.Writer) Notifier {
	var found *CountingNotifier
	if enabled {
		found = &CountingNotifier{Notifier: WriterNotifier{Out: out}}
	}
	// TODO: Fix the typed-nil bug on the next line.
	return found
}
