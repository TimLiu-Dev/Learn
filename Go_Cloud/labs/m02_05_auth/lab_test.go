package auth

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"
)

var now = time.Date(2027, 1, 1, 0, 0, 0, 0, time.UTC)

func good() Claims {
	return Claims{Subject: "ann", Issuer: "https://id.example", Audience: []string{"web", "ledger"},
		Expires: now.Add(time.Minute), Scopes: []string{"accounts:read"}}
}

func TestValidateClaims(t *testing.T) {
	tests := map[string]struct {
		change func(*Claims)
		ok     bool
	}{
		"valid":               {func(*Claims) {}, true},
		"other issuer":        {func(c *Claims) { c.Issuer = "https://evil.example" }, false},
		"token for other API": {func(c *Claims) { c.Audience = []string{"web"} }, false},
		"expired":             {func(c *Claims) { c.Expires = now.Add(-time.Second) }, false},
		"expires right now":   {func(c *Claims) { c.Expires = now }, false},
		"no expiry":           {func(c *Claims) { c.Expires = time.Time{} }, false},
		"no subject":          {func(c *Claims) { c.Subject = "" }, false},
	}
	for name, tc := range tests {
		t.Run(name, func(t *testing.T) {
			c := good()
			tc.change(&c)
			err := ValidateClaims(c, "https://id.example", "ledger", now)
			if tc.ok && err != nil || !tc.ok && !errors.Is(err, ErrInvalidToken) {
				t.Errorf("ValidateClaims() = %v, want ok = %v", err, tc.ok)
			}
		})
	}
}

func server() http.Handler {
	verify := func(_ context.Context, raw string) (Claims, error) {
		c := good()
		switch raw {
		case "ann":
		case "bob":
			c.Subject = "bob"
		case "no-scope":
			c.Scopes = []string{"accounts:write"}
		default:
			return Claims{}, errors.New("signature mismatch for key 7f3a")
		}
		return c, nil
	}
	mux := http.NewServeMux()
	mux.Handle("GET /accounts/{id}", RequireAuth(verify, RequireScope("accounts:read",
		GetAccount(map[string]Account{"1": {"1", "ann", "Savings"}}))))
	return mux
}

func get(path, authorization string) *httptest.ResponseRecorder {
	r := httptest.NewRequest("GET", path, nil)
	if authorization != "" {
		r.Header.Set("Authorization", authorization)
	}
	w := httptest.NewRecorder()
	server().ServeHTTP(w, r)
	return w
}

func TestAPI(t *testing.T) {
	tests := []struct {
		name, path, header string
		want               int
	}{
		{"owner", "/accounts/1", "Bearer ann", 200},
		{"no header", "/accounts/1", "", 401},
		{"wrong scheme", "/accounts/1", "Basic ann", 401},
		{"empty token", "/accounts/1", "Bearer ", 401},
		{"forged token", "/accounts/1", "Bearer forged", 401},
		{"missing scope", "/accounts/1", "Bearer no-scope", 403},
		{"other user", "/accounts/1", "Bearer bob", 404},
		{"unknown account", "/accounts/9", "Bearer ann", 404},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			w := get(tc.path, tc.header)
			if w.Code != tc.want {
				t.Fatalf("status = %d, want %d", w.Code, tc.want)
			}
			if tc.want != 200 && strings.Contains(w.Body.String(), "Savings") {
				t.Error("the response leaks account data")
			}
			if tc.want == 401 && !strings.HasPrefix(w.Header().Get("WWW-Authenticate"), "Bearer") {
				t.Error("401 without a WWW-Authenticate: Bearer header")
			}
		})
	}
}

func TestResponsesDoNotLeak(t *testing.T) {
	if body := get("/accounts/1", "Bearer forged").Body.String(); strings.Contains(body, "7f3a") {
		t.Errorf("401 body reveals why the token failed: %q", body)
	}
	other, missing := get("/accounts/1", "Bearer bob"), get("/accounts/9", "Bearer bob")
	if other.Body.String() != missing.Body.String() {
		t.Errorf("%q and %q differ, so an attacker can find out which accounts exist", other.Body, missing.Body)
	}
}
