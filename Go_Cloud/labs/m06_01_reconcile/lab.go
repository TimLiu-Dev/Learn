package reconcile

import "errors"

var (
	ErrNotFound = errors.New("not found")
	ErrConflict = errors.New("object was changed by somebody else")
	ErrNotOwned = errors.New("service exists and belongs to somebody else")
)

type App struct {
	Name   string
	Port   int
	Expose bool
}

type Service struct {
	Name    string
	Port    int
	Owner   string // the app that created it
	Version int    // send back the version you read; an old one causes ErrConflict
}

// API is a tiny Kubernetes API server. The Get methods return ErrNotFound.
type API interface {
	GetApp(name string) (App, error)
	GetService(name string) (Service, error)
	CreateService(s Service) error
	UpdateService(s Service) error
	DeleteService(name string) error
}

// Reconcile makes sure that a Service with the same name and port exists for an App with
// Expose, and that there is none if the App is gone or not exposed.
//
//   - It writes nothing if reality is already right.
//   - It never changes or deletes a Service with another Owner. If it needs that name,
//     it returns ErrNotOwned.
//   - ErrConflict is not a failure: return requeue = true and a nil error.
//   - Every other API error is returned.
func Reconcile(api API, name string) (requeue bool, err error) {
	// TODO: 1. read both objects  2. decide what should be  3. write only the difference
	return false, nil
}
