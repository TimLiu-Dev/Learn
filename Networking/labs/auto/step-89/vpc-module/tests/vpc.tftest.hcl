# Run from vpc-module/:  tofu init && tofu test     (or: terraform init && terraform test)
mock_provider "aws" {}

variables {
  name     = "lab"
  vpc_cidr = "10.100.0.0/16"
}

run "subnets_are_carved_from_the_vpc" {
  command = plan

  assert {
    condition     = length(aws_subnet.this) == 3
    error_message = "expected three subnets"
  }
  assert {
    condition     = aws_subnet.this[2].cidr_block == "10.100.2.0/24"
    error_message = "third subnet should be 10.100.2.0/24"
  }
}

run "subnets_attach_to_their_vpc" {
  # command = apply (the default) against the mock: ids are random strings, nothing real is created
  assert {
    condition     = alltrue([for s in aws_subnet.this : s.vpc_id == aws_vpc.this.id])
    error_message = "every subnet must point at the VPC"
  }
}

run "rejects_a_cidr_outside_10_slash_8" {
  command = plan
  variables {
    vpc_cidr = "192.168.0.0/16"
  }
  expect_failures = [var.vpc_cidr]
}

run "rejects_a_vpc_smaller_than_slash_20" {
  command = plan
  variables {
    vpc_cidr = "10.100.0.0/24"
  }
  expect_failures = [var.vpc_cidr]
}
