# Application Desk on AWS: ECS Fargate behind an ALB (+ WAF), RDS PostgreSQL, Cognito sign-in, Secrets Manager,
# CloudWatch logs and alarms, ECR, and a GitHub OIDC deploy role. See README.md for the picture and the runbook.
terraform {
  required_version = ">= 1.10"         # S3 native state locking (use_lockfile), no DynamoDB table needed

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.80"
    }
  }

  # Partial configuration: bucket / key / region are passed at init (see README.md and the deploy workflow), so no
  # account-specific value is committed.  terraform init -backend-config=backend.hcl
  backend "s3" {
    encrypt      = true
    use_lockfile = true
  }
}

provider "aws" {
  region = var.region

  default_tags {
    tags = {
      Application = "application-desk"
      Environment = var.environment
      ManagedBy   = "terraform"
    }
  }
}

data "aws_caller_identity" "current" {}
data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  name = "appdesk-${var.environment}"
  azs  = slice(data.aws_availability_zones.available.names, 0, 2)
  url  = "https://${var.app_domain}"
}
