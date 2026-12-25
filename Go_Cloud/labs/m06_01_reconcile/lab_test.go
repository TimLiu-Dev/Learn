package reconcile

import (
	"errors"
	"testing"
)

type fakeAPI struct {
	apps     map[string]App
	services map[string]Service
	writes   int
	conflict bool // the next update meets a conflict
	getErr   error
}

func (f *fakeAPI) GetApp(name string) (App, error) {
	if f.getErr != nil {
		return App{}, f.getErr
	}
	a, ok := f.apps[name]
	if !ok {
		return App{}, ErrNotFound
	}
	return a, nil
}

func (f *fakeAPI) GetService(name string) (Service, error) {
	s, ok := f.services[name]
	if !ok {
		return Service{}, ErrNotFound
	}
	return s, nil
}

func (f *fakeAPI) CreateService(s Service) error {
	f.writes++
	s.Version = 1
	f.services[s.Name] = s
	return nil
}

func (f *fakeAPI) UpdateService(s Service) error {
	f.writes++
	if f.conflict || s.Version != f.services[s.Name].Version {
		f.conflict = false
		return ErrConflict
	}
	s.Version++
	f.services[s.Name] = s
	return nil
}

func (f *fakeAPI) DeleteService(name string) error {
	f.writes++
	delete(f.services, name)
	return nil
}

func cluster(app *App, svc *Service) *fakeAPI {
	f := &fakeAPI{apps: map[string]App{}, services: map[string]Service{}}
	if app != nil {
		f.apps["shop"] = *app
	}
	if svc != nil {
		f.services["shop"] = *svc
	}
	return f
}

func TestReconcile(t *testing.T) {
	exposed, hidden := &App{"shop", 8080, true}, &App{"shop", 8080, false}
	ours, foreign := &Service{"shop", 8080, "shop", 4}, &Service{"shop", 5432, "database-team", 9}
	tests := []struct {
		name       string
		app        *App
		svc        *Service
		wantPort   int // 0: there must be no service
		wantWrites int
		wantErr    error
	}{
		{"creates a missing service", exposed, nil, 8080, 1, nil},
		{"does nothing if all is right", exposed, ours, 8080, 0, nil},
		{"repairs a changed port", exposed, &Service{"shop", 9999, "shop", 4}, 8080, 1, nil},
		{"deletes when no longer exposed", hidden, ours, 0, 1, nil},
		{"deletes when the app is gone", nil, ours, 0, 1, nil},
		{"nothing wanted, nothing there", nil, nil, 0, 0, nil},
		{"refuses to take over a foreign service", exposed, foreign, 5432, 0, ErrNotOwned},
		{"keeps a foreign service when the app is gone", nil, foreign, 5432, 0, nil},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			f := cluster(tc.app, tc.svc)
			requeue, err := Reconcile(f, "shop")
			if requeue || !errors.Is(err, tc.wantErr) {
				t.Errorf("Reconcile() = %v, %v; want false, %v", requeue, err, tc.wantErr)
			}
			if got := f.services["shop"].Port; got != tc.wantPort {
				t.Errorf("service port = %d, want %d", got, tc.wantPort)
			}
			if f.writes != tc.wantWrites {
				t.Errorf("writes = %d, want %d", f.writes, tc.wantWrites)
			}
			_, _ = Reconcile(f, "shop")
			if f.writes != tc.wantWrites {
				t.Error("a second run wrote again: in a real cluster this never ends")
			}
		})
	}
}

func TestReconcile_ConflictIsRequeued(t *testing.T) {
	f := cluster(&App{"shop", 8080, true}, &Service{"shop", 1, "shop", 4})
	f.conflict = true
	if requeue, err := Reconcile(f, "shop"); !requeue || err != nil {
		t.Fatalf("Reconcile() with a conflict = %v, %v; want true, nil", requeue, err)
	}
	if requeue, err := Reconcile(f, "shop"); requeue || err != nil || f.services["shop"].Port != 8080 {
		t.Errorf("second run = %v, %v, port %d; want it to succeed", requeue, err, f.services["shop"].Port)
	}
}

func TestReconcile_APIErrorIsNotAMissingApp(t *testing.T) {
	f := cluster(&App{"shop", 8080, true}, &Service{"shop", 8080, "shop", 4})
	f.getErr = errors.New("api server timeout")
	if _, err := Reconcile(f, "shop"); !errors.Is(err, f.getErr) {
		t.Errorf("Reconcile() = %v, want the API error", err)
	}
	if len(f.services) != 1 {
		t.Error("the service was deleted because of a timeout: this mistake causes real outages")
	}
}
