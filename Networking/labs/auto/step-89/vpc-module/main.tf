# A small VPC module: one VPC and N subnets carved with cidrsubnet() (8 extra prefix bits).
# Unit-tested with `tofu test` / `terraform test` against a MOCKED aws provider:
# no AWS account, no credentials, nothing created in the cloud.
terraform {
  required_version = ">= 1.7"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

variable "name" {
  type = string
}

variable "vpc_cidr" {
  type        = string
  description = "IPv4 CIDR of the VPC: inside 10.0.0.0/8, /16 to /20."
  validation {
    condition = (
      can(cidrnetmask(var.vpc_cidr))
      && startswith(var.vpc_cidr, "10.")
      && tonumber(split("/", var.vpc_cidr)[1]) >= 16
      && tonumber(split("/", var.vpc_cidr)[1]) <= 20
    )
    error_message = "vpc_cidr must be a 10.x.x.x network between /16 and /20."
  }
}

variable "subnet_count" {
  type    = number
  default = 3
}

resource "aws_vpc" "this" {
  cidr_block = var.vpc_cidr # ForceNew in the provider: changing it REPLACES the VPC
  tags       = { Name = var.name }
}

resource "aws_subnet" "this" {
  count      = var.subnet_count
  vpc_id     = aws_vpc.this.id
  cidr_block = cidrsubnet(var.vpc_cidr, 8, count.index) # 8 more bits: a /16 gives /24s
  tags       = { Name = "${var.name}-${count.index}" }
}

output "subnet_cidrs" {
  value = aws_subnet.this[*].cidr_block
}
