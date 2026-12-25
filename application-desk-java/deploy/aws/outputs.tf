output "app_url" {
  value = local.url
}

output "load_balancer_dns" {
  description = "Point app_domain here (CNAME or alias) if route53_zone_id was not given."
  value       = aws_lb.main.dns_name
}

output "ecr_repository_url" {
  value = aws_ecr_repository.app.repository_url
}

output "ecs_cluster" {
  value = aws_ecs_cluster.main.name
}

output "ecs_service" {
  value = aws_ecs_service.app.name
}

output "cognito_user_pool_id" {
  value = aws_cognito_user_pool.main.id
}

output "cognito_hosted_ui" {
  value = "https://${aws_cognito_user_pool_domain.main.domain}.auth.${var.region}.amazoncognito.com"
}

output "ai_api_key_secret" {
  description = "Put the model API key here once:  aws secretsmanager put-secret-value --secret-id <this> --secret-string <key>"
  value       = aws_secretsmanager_secret.ai_api_key.name
}

output "github_deploy_role_arn" {
  description = "Set as the AWS_DEPLOY_ROLE_ARN variable of the GitHub repository."
  value       = try(aws_iam_role.github_deploy[0].arn, "")
}
