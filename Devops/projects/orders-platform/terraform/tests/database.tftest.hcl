# Runs without an AWS account: terraform test
mock_provider "aws" {}

override_module {
  target = module.vpc
  outputs = {
    vpc_id                     = "vpc-12345678"
    private_subnets            = ["subnet-aaaaaaaa", "subnet-bbbbbbbb"]
    database_subnet_group_name = "orders-lab"
  }
}

override_module {
  target = module.eks
  outputs = {
    cluster_name           = "orders-lab"
    node_security_group_id = "sg-12345678"
  }
}

run "database_is_safe" {
  command = plan

  assert {
    condition     = aws_db_instance.orders.multi_az && aws_db_instance.orders.storage_encrypted
    error_message = "The database must be Multi-AZ and encrypted."
  }

  assert {
    condition     = aws_vpc_security_group_ingress_rule.db_from_nodes.cidr_ipv4 == null
    error_message = "The database must only accept traffic from the node security group, never an IP range."
  }
}
