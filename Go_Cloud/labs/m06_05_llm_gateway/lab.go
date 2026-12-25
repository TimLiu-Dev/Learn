package gateway

import (
	"context"
	"errors"
	"sync"
)

var (
	ErrBudget     = errors.New("token budget is used up")
	ErrOverloaded = errors.New("model is overloaded")
)

// Model answers a prompt and reports how many tokens were really used (at most maxTokens).
// With an error, nothing was used.
type Model func(ctx context.Context, prompt string, maxTokens int) (answer string, used int, err error)

type Gateway struct {
	Main   Model
	Backup Model // used only if Main returns ErrOverloaded; may be nil
	Limit  int   // tokens for each customer

	mu    sync.Mutex
	spent map[string]int
}

// Complete reserves maxTokens for the customer, asks a model, and gives back unused tokens.
//
//   - If spent + maxTokens is more than Limit, return ErrBudget without calling a model.
//   - A failed call costs nothing.
//   - Requests run in parallel: do not hold mu during a call.
func (g *Gateway) Complete(ctx context.Context, customer, prompt string, maxTokens int) (string, error) {
	// TODO
	answer, _, err := g.Main(ctx, prompt, maxTokens)
	return answer, err
}

// Spent returns the tokens that the customer has used or reserved.
func (g *Gateway) Spent(customer string) int {
	g.mu.Lock()
	defer g.mu.Unlock()
	return g.spent[customer]
}
