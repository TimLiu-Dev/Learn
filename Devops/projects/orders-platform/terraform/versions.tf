terraform {
  required_version = ">= 1.11"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 6.0" }
  }

  # Step 1 uses local state. Create the bucket, fill this in, then run: terraform init -migrate-state
  # backend "s3" {
  #   bucket       = "YOUR-UNIQUE-STATE-BUCKET"
  #   key          = "orders/terraform.tfstate"
  #   region       = "us-east-1"
  #   encrypt      = true
  #   use_lockfile = true
  # }
}

provider "aws" {
  region = "us-east-1"
  default_tags {
    tags = { project = "orders-platform", owner = "learning", ttl = "same-day" }
  }
}
