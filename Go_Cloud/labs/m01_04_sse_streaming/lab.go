package sse

import (
	"net/http"
)

// StreamHandler streams tokens as Server-Sent Events using Go's http.NewResponseController
// so it works even when wrapped by logging/metrics middleware.
func StreamHandler(w http.ResponseWriter, r *http.Request, tokenStream <-chan string) {
	// TODO:
	// 1. Set headers: Content-Type: text/event-stream, Cache-Control: no-cache
	// 2. rc := http.NewResponseController(w); rc.Flush()
	// 3. Select on <-r.Context().Done() and <-tokenStream. Send each token as one event and flush it.
	//    A token may contain "\n"; every line of it needs its own "data: " prefix, or the frame breaks:
	//    "a\nb" must be sent as "data: a\ndata: b\n\n".
	//    When tokenStream closes, emit "data: [DONE]\n\n", flush, and return.
}
