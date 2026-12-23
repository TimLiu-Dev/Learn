terraform {
  required_version = ">= 1.11"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }

  # Bucket name comes from: terraform init -backend-config="bucket=..."
  backend "s3" {
    key          = "labs/queue.tfstate"
    region       = "us-east-1"
    use_lockfile = true # Locks with an S3 conditional write; no DynamoDB table needed
  }
}

provider "aws" {
  region = "us-east-1"

  default_tags {
    tags = { project = "aws-course-labs" }
  }
}

variable "max_receive_count" {
  description = "Failed receives before a message moves to the DLQ"
  type        = number
  default     = 3

  validation {
    condition     = var.max_receive_count >= 1 && var.max_receive_count <= 1000
    error_message = "max_receive_count must be between 1 and 1000."
  }
}

resource "aws_sqs_queue" "dlq" {
  name                      = "tf-lab-dlq"
  message_retention_seconds = 1209600 # 14 days, the maximum
}

resource "aws_sqs_queue" "main" {
  name                       = "tf-lab-main"
  visibility_timeout_seconds = 60

  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.dlq.arn
    maxReceiveCount     = var.max_receive_count
  })
}

output "queue_url" {
  value = aws_sqs_queue.main.url
}
