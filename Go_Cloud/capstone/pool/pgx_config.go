package pool

import (
	"fmt"
	"time"
)

// PgxPoolSettings holds the pgxpool settings this service will use once Milestone 1
// connects it to PostgreSQL. Nothing opens a database connection yet.
type PgxPoolSettings struct {
	MaxConns          int32
	MinConns          int32
	MaxConnLifetime   time.Duration
	MaxConnIdleTime   time.Duration
	HealthCheckPeriod time.Duration
	ConnectTimeout    time.Duration
}

// DefaultProductionSettings returns starting values. Load-test before trusting them.
//   - MaxConns 8: k8s/deployment.yaml can scale to 10 pods, and PostgreSQL accepts
//     100 connections by default. 10 pods x 8 = 80 leaves room for migrations and psql.
//   - MinConns 2: keeps a few warm connections for bursts.
//   - MaxConnLifetime 1h: recycles connections, so pods move to a new primary after failover.
//   - HealthCheckPeriod 30s: replaces connections silently dropped by a NAT or firewall.
func DefaultProductionSettings() PgxPoolSettings {
	return PgxPoolSettings{
		MaxConns:          8,
		MinConns:          2,
		MaxConnLifetime:   1 * time.Hour,
		MaxConnIdleTime:   15 * time.Minute,
		HealthCheckPeriod: 30 * time.Second,
		ConnectTimeout:    5 * time.Second,
	}
}

// ValidatePoolConfig checks one pod's pool and the total over all pods. The limit that
// matters is the database's max_connections, shared by every replica.
func ValidatePoolConfig(s PgxPoolSettings, maxReplicas, dbMaxConnections int) error {
	if s.MaxConns <= 0 {
		return fmt.Errorf("maxConns (%d) must be positive", s.MaxConns)
	}
	if s.MinConns < 0 || s.MinConns > s.MaxConns {
		return fmt.Errorf("minConns (%d) must be between 0 and maxConns (%d)", s.MinConns, s.MaxConns)
	}
	const reserved = 10 // migrations, monitoring, a human with psql
	if total := int(s.MaxConns) * maxReplicas; total > dbMaxConnections-reserved {
		return fmt.Errorf("%d pods x %d connections = %d, but the database allows %d (%d reserved)",
			maxReplicas, s.MaxConns, total, dbMaxConnections, reserved)
	}
	return nil
}
