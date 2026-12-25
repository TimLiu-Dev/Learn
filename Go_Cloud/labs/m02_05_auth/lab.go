package auth

import (
	"context"
	"errors"
	"net/http"
	"time"
)

var ErrInvalidToken = errors.New("invalid token")

type Claims struct {
	Subject  string
	Issuer   string
	Audience []string
	Expires  time.Time
	Scopes   []string
}

// Verifier checks the signature and returns the claims. In production this is go-oidc.
type Verifier func(ctx context.Context, rawToken string) (Claims, error)

type claimsKey struct{}

// ClaimsFrom returns the claims that RequireAuth stored in the context.
func ClaimsFrom(ctx context.Context) (Claims, bool) {
	c, ok := ctx.Value(claimsKey{}).(Claims)
	return c, ok
}

// ValidateClaims returns ErrInvalidToken unless issuer matches, audience is listed,
// now is before Expires, and Subject is not empty.
func ValidateClaims(c Claims, issuer, audience string, now time.Time) error {
	// TODO
	return nil
}

// RequireAuth answers 401 with a WWW-Authenticate: Bearer header unless the request has a
// valid "Authorization: Bearer <token>" header. It stores the claims for ClaimsFrom.
// The reason a token was rejected must not be sent to the client.
func RequireAuth(verify Verifier, next http.Handler) http.Handler {
	// TODO
	return next
}

// RequireScope answers 403 unless the claims contain scope. It runs after RequireAuth.
func RequireScope(scope string, next http.Handler) http.Handler {
	// TODO
	return next
}

type Account struct{ ID, OwnerID, Name string }

// GetAccount serves GET /accounts/{id} from accounts (keyed by id).
// Unknown accounts and other people's accounts give the SAME 404 response.
func GetAccount(accounts map[string]Account) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		// TODO: also check that the account belongs to the caller.
		_, _ = w.Write([]byte(accounts[r.PathValue("id")].Name))
	})
}
