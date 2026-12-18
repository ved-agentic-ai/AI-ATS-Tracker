variable "region" {
  description = "AWS region, e.g. eu-north-1 (Stockholm)."
  type        = string
  default     = "eu-north-1"
}

variable "environment" {
  description = "Short environment name used in resource names: prod, staging, dev."
  type        = string
  default     = "prod"
  validation {
    condition     = can(regex("^[a-z][a-z0-9-]{1,15}$", var.environment))
    error_message = "Use 2-16 lower-case letters, digits or dashes."
  }
}

variable "app_domain" {
  description = "Public host name of the app, e.g. desk.example.com. Must be covered by certificate_arn."
  type        = string
}

variable "certificate_arn" {
  description = "ACM certificate (same region) for app_domain, used by the HTTPS listener."
  type        = string
}

variable "route53_zone_id" {
  description = "Optional hosted zone of app_domain. When set, the alias record to the load balancer is created."
  type        = string
  default     = ""
}

variable "image_tag" {
  description = "Container image tag in ECR to run (the deploy workflow passes the commit SHA)."
  type        = string
  default     = "latest"
}

variable "github_repository" {
  description = "owner/repo allowed to deploy through GitHub OIDC, e.g. ved-agentic-ai/AI-ATS-Tracker. Empty = no deploy role."
  type        = string
  default     = ""
}

variable "cognito_domain_prefix" {
  description = "Prefix of the Cognito hosted sign-in domain (<prefix>.auth.<region>.amazoncognito.com); globally unique."
  type        = string
}

variable "alarm_email" {
  description = "E-mail that receives CloudWatch alarms (confirm the SNS subscription mail). Empty = no subscription."
  type        = string
  default     = ""
}

variable "ai_provider" {
  description = "Model provider for the service: anthropic or openai (key in the ai_api_key secret). Claude Code is local-only."
  type        = string
  default     = "anthropic"
}

variable "ai_model" {
  description = "Model name for the provider; empty uses the service default."
  type        = string
  default     = ""
}

variable "task_cpu" {
  description = "Fargate task CPU units (1024 = 1 vCPU)."
  type        = number
  default     = 1024
}

variable "task_memory" {
  description = "Fargate task memory in MiB."
  type        = number
  default     = 2048
}

variable "desired_count" {
  description = "Tasks to run normally; autoscaling moves between min_count and max_count."
  type        = number
  default     = 2
}

variable "min_count" {
  type    = number
  default = 2
}

variable "max_count" {
  type    = number
  default = 6
}

variable "db_instance_class" {
  description = "RDS instance class. db.t4g.micro is enough for a few hundred users."
  type        = string
  default     = "db.t4g.small"
}

variable "db_multi_az" {
  description = "Standby in a second AZ (recommended for prod; doubles the database cost)."
  type        = bool
  default     = true
}

variable "single_nat_gateway" {
  description = "One NAT gateway for both AZs (cheaper) instead of one per AZ (survives an AZ outage)."
  type        = bool
  default     = true
}

variable "waf_rate_limit" {
  description = "Requests per 5 minutes from one IP before WAF blocks it."
  type        = number
  default     = 2000
}
