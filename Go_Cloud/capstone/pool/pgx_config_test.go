package pool

import "testing"

func TestValidatePoolConfig(t *testing.T) {
	tests := []struct {
		name     string
		cfg      PgxPoolSettings
		replicas int
		dbMax    int
		wantErr  bool
	}{
		{"defaults at full scale", DefaultProductionSettings(), 10, 100, false},
		{"min exceeds max", PgxPoolSettings{MinConns: 9, MaxConns: 8}, 1, 100, true},
		{"negative min", PgxPoolSettings{MinConns: -1, MaxConns: 8}, 1, 100, true},
		{"non-positive max", PgxPoolSettings{}, 1, 100, true},
		{"exactly at the budget", PgxPoolSettings{MaxConns: 9}, 10, 100, false},
		{"one pod is fine", PgxPoolSettings{MaxConns: 50}, 1, 100, false},
		{"autoscaling exhausts the database", PgxPoolSettings{MaxConns: 50}, 20, 100, true},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			if err := ValidatePoolConfig(tc.cfg, tc.replicas, tc.dbMax); (err != nil) != tc.wantErr {
				t.Fatalf("ValidatePoolConfig() error = %v, wantErr = %v", err, tc.wantErr)
			}
		})
	}
}
