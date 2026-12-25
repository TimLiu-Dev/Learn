package config

import "time"

type Config struct {
	Port            int           // PORT, default 8080, from 1 to 65535
	DatabaseURL     string        // DATABASE_URL, required
	ShutdownTimeout time.Duration // SHUTDOWN_TIMEOUT, default 20s, must be positive
}

// LoadConfig reads the settings through getenv, so that tests need no real environment.
// In main, call LoadConfig(os.Getenv).
// If several settings are wrong, the error names all of them.
func LoadConfig(getenv func(string) string) (Config, error) {
	// TODO: collect problems in a []error and return errors.Join(problems...).
	return Config{}, nil
}

// String describes the config for the startup log. It must not contain the password.
func (c Config) String() string {
	// TODO: package net/url has a method that hides the password.
	return c.DatabaseURL
}
