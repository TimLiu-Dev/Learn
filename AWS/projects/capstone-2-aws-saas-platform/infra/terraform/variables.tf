variable "aws_region" {
  description = "AWS region for CloudPulse bootstrap"
  type        = string
  default     = "us-east-1"
}

variable "environment" {
  description = "Deployment environment name"
  type        = string
  default     = "production"

  validation {
    condition     = contains(["staging", "production"], var.environment)
    error_message = "environment must be either 'staging' or 'production'."
  }
}

variable "github_org" {
  description = "GitHub organization or username allowed to assume the OIDC deploy role"
  type        = string
}

variable "github_repo" {
  description = "GitHub repository name allowed to assume the OIDC deploy role"
  type        = string
  default     = "capstone-2-aws-saas-platform"
}

# gh api repos/<org>/<repo> --jq '{owner: .owner.id, repo: .id}'
variable "github_owner_id" {
  description = "Numeric GitHub owner ID (part of the immutable OIDC subject)"
  type        = string
}

variable "github_repo_id" {
  description = "Numeric GitHub repository ID (part of the immutable OIDC subject)"
  type        = string
}

variable "create_oidc_provider" {
  description = "Set false if the GitHub OIDC provider already exists in this AWS account"
  type        = bool
  default     = true
}
