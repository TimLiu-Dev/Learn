# A private PostgreSQL inside the customer's own AWS account. Given to you: read it, then run
#   terraform init -backend=false && terraform validate
# "terraform apply" creates real resources that cost money. Not needed for this course.

terraform {
  required_version = ">= 1.15"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }
}

provider "aws" {
  region = var.region
}

variable "region" { type = string }
variable "vpc_id" { type = string }

variable "private_subnet_ids" {
  type        = list(string)
  description = "At least two, in different availability zones."
}

variable "app_security_group_id" {
  type        = string
  description = "Security group of the machines that run the pods."
}

resource "aws_db_subnet_group" "db" {
  name       = "aegisops"
  subnet_ids = var.private_subnet_ids
}

resource "aws_security_group" "db" {
  name   = "aegisops-db"
  vpc_id = var.vpc_id
}

# Only the application may connect. There is no rule for an address range.
resource "aws_vpc_security_group_ingress_rule" "from_app" {
  security_group_id            = aws_security_group.db.id
  referenced_security_group_id = var.app_security_group_id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}

resource "aws_db_instance" "db" {
  identifier     = "aegisops"
  engine         = "postgres"
  engine_version = "18"
  instance_class = "db.t4g.medium"
  db_name        = "aegisops"

  allocated_storage = 50
  storage_type      = "gp3"
  storage_encrypted = true

  username                    = "aegisops_admin"
  manage_master_user_password = true # AWS keeps it in Secrets Manager. It never enters the state file.

  db_subnet_group_name   = aws_db_subnet_group.db.name
  vpc_security_group_ids = [aws_security_group.db.id]
  publicly_accessible    = false
  multi_az               = true

  backup_retention_period   = 14
  deletion_protection       = true
  skip_final_snapshot       = false
  final_snapshot_identifier = "aegisops-final"
}

output "database_address" { value = aws_db_instance.db.address }
output "password_secret_arn" { value = aws_db_instance.db.master_user_secret[0].secret_arn }
