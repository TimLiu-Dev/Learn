package plan

// Plan is the part of `terraform show -json tfplan` that this check needs.
type Plan struct {
	ResourceChanges []struct {
		Address string `json:"address"`
		Type    string `json:"type"`
		Change  struct {
			Actions []string       `json:"actions"` // ["create"], ["update"], ["delete"], ["delete","create"]...
			After   map[string]any `json:"after"`   // null when the resource is deleted
		} `json:"change"`
	} `json:"resource_changes"`
}

// Review returns one message per problem, in plan order. Each message starts with the
// resource address. Invalid JSON returns an error.
//
//  1. any aws_db_instance whose actions include "delete" (a replacement counts)
//  2. any aws_vpc_security_group_ingress_rule that will exist afterwards with
//     cidr_ipv4 "0.0.0.0/0" and a from_port other than 443
//  3. any aws_db_instance that will exist afterwards with publicly_accessible = true
func Review(planJSON []byte) ([]string, error) {
	// TODO: numbers in map[string]any decode as float64.
	return nil, nil
}
