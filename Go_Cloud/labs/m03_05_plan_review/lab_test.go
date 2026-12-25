package plan

import (
	"strings"
	"testing"
)

func change(address, typ, actions, after string) string {
	return `{"address":"` + address + `","type":"` + typ + `","change":{"actions":` + actions + `,"after":` + after + `}}`
}

func review(t *testing.T, changes ...string) []string {
	t.Helper()
	got, err := Review([]byte(`{"format_version":"1.2","resource_changes":[` + strings.Join(changes, ",") + `]}`))
	if err != nil {
		t.Fatalf("Review() error = %v", err)
	}
	return got
}

func TestReview(t *testing.T) {
	const db, rule = "aws_db_instance", "aws_vpc_security_group_ingress_rule"
	tests := []struct {
		name, change string
		bad          bool
	}{
		{"create a private database", change("x", db, `["create"]`, `{"publicly_accessible":false}`), false},
		{"no change", change("x", db, `["no-op"]`, `{"publicly_accessible":false}`), false},
		{"delete a database", change("x", db, `["delete"]`, `null`), true},
		{"replace a database", change("x", db, `["delete","create"]`, `{"publicly_accessible":false}`), true},
		{"replace, create first", change("x", db, `["create","delete"]`, `{}`), true},
		{"public database", change("x", db, `["update"]`, `{"publicly_accessible":true}`), true},
		{"https for everyone", change("x", rule, `["create"]`, `{"cidr_ipv4":"0.0.0.0/0","from_port":443}`), false},
		{"postgres for everyone", change("x", rule, `["create"]`, `{"cidr_ipv4":"0.0.0.0/0","from_port":5432}`), true},
		{"postgres inside the network", change("x", rule, `["create"]`, `{"cidr_ipv4":"10.0.0.0/16","from_port":5432}`), false},
		{"every port for everyone", change("x", rule, `["create"]`, `{"cidr_ipv4":"0.0.0.0/0","from_port":null}`), true},
		{"open rule removed", change("x", rule, `["delete"]`, `null`), false},
		{"delete something else", change("x", "aws_ecr_repository", `["delete"]`, `null`), false},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			got := review(t, tc.change)
			if tc.bad && (len(got) != 1 || !strings.HasPrefix(got[0], "x")) {
				t.Errorf("Review() = %q, want one message that starts with the address", got)
			}
			if !tc.bad && len(got) != 0 {
				t.Errorf("Review() = %q, want no findings", got)
			}
		})
	}
}

func TestReview_KeepsOrder(t *testing.T) {
	got := review(t,
		change("first", "aws_db_instance", `["delete"]`, `null`),
		change("second", "aws_vpc_security_group_ingress_rule", `["create"]`, `{"cidr_ipv4":"0.0.0.0/0","from_port":22}`))
	if len(got) != 2 || !strings.HasPrefix(got[0], "first") || !strings.HasPrefix(got[1], "second") {
		t.Errorf("Review() = %q, want findings for first, then second", got)
	}
}

func TestReview_InvalidJSON(t *testing.T) {
	if _, err := Review([]byte(`not json`)); err == nil {
		t.Error("Review(invalid JSON) must return an error: a broken check must not look like a clean plan")
	}
}
