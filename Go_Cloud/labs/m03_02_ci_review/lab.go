package review

import (
	"context"
	"encoding/json"
	"errors"
	"net/http"
)

var ErrNotFound = errors.New("not found")

// maxBody is the largest response we are willing to read.
const maxBody = 1 << 20

// FetchJSON gets url and decodes the JSON response into a T.
//
// TODO: five defects to fix:
//  1. the request ignores ctx (linter: noctx)
//  2. the response body is never closed (linter: bodyclose)
//  3. a 404 should return ErrNotFound, and any other status except 200 an error
//  4. the decode error is ignored (linter: errcheck)
//  5. a huge response would be read completely; stop after maxBody bytes
//
// Every returned error should say which url failed, and errors.Is must still work.
func FetchJSON[T any](ctx context.Context, client *http.Client, url string) (T, error) {
	var v T
	resp, err := client.Get(url)
	if err != nil {
		return v, err
	}
	json.NewDecoder(resp.Body).Decode(&v)
	return v, nil
}
