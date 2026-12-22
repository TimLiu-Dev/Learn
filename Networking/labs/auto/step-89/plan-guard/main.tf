# Plan-guard demo with no cloud at all: terraform_data is built into Terraform and OpenTofu.
# It stands in for aws_vpc: like cidr_block, changing triggers_replace forces a REPLACEMENT,
# while changing only `input` is an in-place update.
variable "vpc_cidr" {
  type    = string
  default = "10.100.0.0/16"
}

variable "description" {
  type    = string
  default = "core VPC"
}

resource "terraform_data" "core_vpc" {
  triggers_replace = var.vpc_cidr
  input            = var.description

  # Step 7 of the lab: uncomment, then plan the CIDR change again.
  # lifecycle {
  #   prevent_destroy = true
  # }
}
