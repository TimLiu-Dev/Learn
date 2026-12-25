package config

import (
	"strings"
	"testing"
	"time"
)

func env(m map[string]string) func(string) string {
	return func(k string) string { return m[k] }
}

const dbURL = "postgres://ledger:s3cret@db:5432/ledger"

func TestLoadConfig_Defaults(t *testing.T) {
	got, err := LoadConfig(env(map[string]string{"DATABASE_URL": dbURL}))
	want := Config{Port: 8080, DatabaseURL: dbURL, ShutdownTimeout: 20 * time.Second}
	if err != nil || got != want {
		t.Fatalf("LoadConfig() = %+v, %v; want %+v", got, err, want)
	}
}

func TestLoadConfig_Overrides(t *testing.T) {
	got, err := LoadConfig(env(map[string]string{"DATABASE_URL": dbURL, "PORT": "9000", "SHUTDOWN_TIMEOUT": "5s"}))
	if err != nil || got.Port != 9000 || got.ShutdownTimeout != 5*time.Second {
		t.Fatalf("LoadConfig() = %+v, %v; want port 9000 and 5s", got, err)
	}
}

func TestLoadConfig_Invalid(t *testing.T) {
	tests := map[string]map[string]string{
		"DATABASE_URL":      {},
		"PORT":              {"DATABASE_URL": dbURL, "PORT": "http"},
		"PORT ":             {"DATABASE_URL": dbURL, "PORT": "70000"},
		"PORT  ":            {"DATABASE_URL": dbURL, "PORT": "0"},
		"SHUTDOWN_TIMEOUT":  {"DATABASE_URL": dbURL, "SHUTDOWN_TIMEOUT": "20"},
		"SHUTDOWN_TIMEOUT ": {"DATABASE_URL": dbURL, "SHUTDOWN_TIMEOUT": "-5s"},
	}
	for name, vars := range tests {
		name = strings.TrimSpace(name)
		if _, err := LoadConfig(env(vars)); err == nil || !strings.Contains(err.Error(), name) {
			t.Errorf("%v: error = %v, want one that names %s", vars, err, name)
		}
	}
}

func TestLoadConfig_ReportsEveryProblem(t *testing.T) {
	_, err := LoadConfig(env(map[string]string{"PORT": "x", "SHUTDOWN_TIMEOUT": "y"}))
	if err == nil {
		t.Fatal("want an error")
	}
	for _, name := range []string{"PORT", "DATABASE_URL", "SHUTDOWN_TIMEOUT"} {
		if !strings.Contains(err.Error(), name) {
			t.Errorf("error %q does not mention %s", err, name)
		}
	}
}

func TestString_HidesPassword(t *testing.T) {
	s := Config{Port: 8080, DatabaseURL: dbURL}.String()
	if strings.Contains(s, "s3cret") {
		t.Errorf("String() reveals the password: %s", s)
	}
	if !strings.Contains(s, "db:5432") || !strings.Contains(s, "8080") {
		t.Errorf("String() = %q, want the port and database host for debugging", s)
	}
}
