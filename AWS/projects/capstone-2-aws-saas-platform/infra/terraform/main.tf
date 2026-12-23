terraform {
  required_version = ">= 1.10.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.75"
    }
  }

  # Remote encrypted state backend with locking.
  # Bucket names are global, so pass yours at init: terraform init -backend-config="bucket=<name>"
  backend "s3" {
    key          = "foundation/production/terraform.tfstate"
    region       = "us-east-1"
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Platform    = "CloudPulse"
      Environment = var.environment
      ManagedBy   = "Terraform"
    }
  }
}

data "aws_caller_identity" "current" {}

locals {
  name_prefix = "cloudpulse-${var.environment}"
}

# =============================================================================
# 1. GitHub Actions OIDC Federation (Zero Static Access Keys!)
# =============================================================================
resource "aws_iam_openid_connect_provider" "github" {
  count = var.create_oidc_provider ? 1 : 0

  url             = "https://token.actions.githubusercontent.com"
  client_id_list  = ["sts.amazonaws.com"]
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1", "1c58a3a8518e8759bf075b76b750d4f2df264fcd"]
}

locals {
  github_oidc_provider_arn = var.create_oidc_provider ? aws_iam_openid_connect_provider.github[0].arn : "arn:aws:iam::${data.aws_caller_identity.current.account_id}:oidc-provider/token.actions.githubusercontent.com"
}

locals {
  # Repositories created on or after 2026-07-15 use immutable subjects with owner and repo IDs
  github_subject = "repo:${var.github_org}@${var.github_owner_id}/${var.github_repo}@${var.github_repo_id}"

  # Pull request code is unreviewed, so it gets a role that can only read (cdk diff).
  github_role_subjects = {
    deploy  = "${local.github_subject}:environment:production"
    preview = "${local.github_subject}:pull_request"
  }
}

data "aws_iam_policy_document" "github_oidc_trust" {
  for_each = local.github_role_subjects

  statement {
    sid     = "AllowGitHubActionsOidc"
    effect  = "Allow"
    actions = ["sts:AssumeRoleWithWebIdentity"]

    principals {
      type        = "Federated"
      identifiers = [local.github_oidc_provider_arn]
    }

    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:aud"
      values   = ["sts.amazonaws.com"]
    }

    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:sub"
      values   = [each.value]
    }
  }
}

resource "aws_iam_role" "github_deploy" {
  name                 = "${local.name_prefix}-github-oidc-deploy"
  assume_role_policy   = data.aws_iam_policy_document.github_oidc_trust["deploy"].json
  max_session_duration = 3600
}

data "aws_iam_policy_document" "github_deploy_permissions" {
  # Allow assuming CDK bootstrap roles for cdk synth/diff/deploy
  statement {
    sid     = "AssumeCdkBootstrapRoles"
    effect  = "Allow"
    actions = ["sts:AssumeRole"]
    resources = [
      "arn:aws:iam::${data.aws_caller_identity.current.account_id}:role/cdk-hnb659fds-*",
    ]
  }

  # Allow ECR image push & ECS deployment verification / rollback
  statement {
    sid    = "EcrImagePush"
    effect = "Allow"
    actions = [
      "ecr:BatchCheckLayerAvailability",
      "ecr:CompleteLayerUpload",
      "ecr:InitiateLayerUpload",
      "ecr:PutImage",
      "ecr:UploadLayerPart",
      "ecr:BatchGetImage",
    ]
    resources = ["arn:aws:ecr:${var.aws_region}:${data.aws_caller_identity.current.account_id}:repository/cloudpulse-*"]
  }

  statement {
    sid       = "EcrLogin"
    effect    = "Allow"
    actions   = ["ecr:GetAuthorizationToken"]
    resources = ["*"]
  }

  statement {
    sid    = "EcsReadForRollbackGuard"
    effect = "Allow"
    actions = [
      "ecs:DescribeServices",
      "ecs:DescribeTaskDefinition",
      "cloudformation:DescribeStacks",
      "cloudwatch:DescribeAlarms",
      "cloudwatch:GetMetricStatistics",
    ]
    resources = ["*"]
  }

  statement {
    sid       = "EcsRollback"
    effect    = "Allow"
    actions   = ["ecs:UpdateService"]
    resources = ["arn:aws:ecs:${var.aws_region}:${data.aws_caller_identity.current.account_id}:service/cloudpulse-*/cloudpulse-*"]
  }
}

resource "aws_iam_role_policy" "github_deploy" {
  name   = "${local.name_prefix}-github-oidc-policy"
  role   = aws_iam_role.github_deploy.id
  policy = data.aws_iam_policy_document.github_deploy_permissions.json
}

resource "aws_iam_role" "github_preview" {
  name                 = "${local.name_prefix}-github-oidc-preview"
  assume_role_policy   = data.aws_iam_policy_document.github_oidc_trust["preview"].json
  max_session_duration = 3600
}

resource "aws_iam_role_policy" "github_preview" {
  name = "${local.name_prefix}-github-oidc-preview-policy"
  role = aws_iam_role.github_preview.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid      = "AssumeCdkLookupRoleOnly"
      Effect   = "Allow"
      Action   = "sts:AssumeRole"
      Resource = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:role/cdk-hnb659fds-lookup-role-*"
    }]
  })
}

# =============================================================================
# 2. Outputs
# =============================================================================
output "github_deploy_role_arn" {
  value       = aws_iam_role.github_deploy.arn
  description = "Set this ARN as GitHub Actions repository variable AWS_DEPLOY_ROLE_ARN"
}

output "github_preview_role_arn" {
  value       = aws_iam_role.github_preview.arn
  description = "Set this ARN as GitHub Actions repository variable AWS_PREVIEW_ROLE_ARN"
}
