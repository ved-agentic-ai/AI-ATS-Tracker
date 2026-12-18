# --- Container registry
resource "aws_ecr_repository" "app" {
  name                 = "application-desk"
  image_tag_mutability = "IMMUTABLE"          # a tag (commit SHA) always means the same image
  image_scanning_configuration {
    scan_on_push = true                       # basic vulnerability scan of every pushed image
  }
  encryption_configuration {
    encryption_type = "AES256"
  }
}

resource "aws_ecr_lifecycle_policy" "app" {
  repository = aws_ecr_repository.app.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep the last 30 images"
      selection    = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = 30 }
      action       = { type = "expire" }
    }]
  })
}

# --- PostgreSQL. The master password is generated and rotated by RDS in Secrets Manager
# (manage_master_user_password), so it never appears in Terraform state, code or logs.
resource "aws_db_subnet_group" "main" {
  name       = local.name
  subnet_ids = aws_subnet.private[*].id
}

resource "aws_db_parameter_group" "pg16" {
  name   = "${local.name}-pg16"
  family = "postgres16"
  parameter {
    name  = "rds.force_ssl"
    value = "1"                               # TLS only
  }
  parameter {
    name  = "log_min_duration_statement"
    value = "1000"                            # log statements slower than 1 s
  }
}

resource "aws_db_instance" "main" {
  identifier                      = local.name
  engine                          = "postgres"
  engine_version                  = "16"
  instance_class                  = var.db_instance_class
  allocated_storage               = 20
  max_allocated_storage           = 200       # storage autoscaling
  storage_type                    = "gp3"
  storage_encrypted               = true
  db_name                         = "appdesk"
  username                        = "appdesk"
  manage_master_user_password     = true
  db_subnet_group_name            = aws_db_subnet_group.main.name
  vpc_security_group_ids          = [aws_security_group.db.id]
  parameter_group_name            = aws_db_parameter_group.pg16.name
  multi_az                        = var.db_multi_az
  publicly_accessible             = false
  backup_retention_period         = 14
  backup_window                   = "02:00-03:00"
  maintenance_window              = "sun:03:30-sun:04:30"
  auto_minor_version_upgrade      = true
  deletion_protection             = true
  skip_final_snapshot             = false
  final_snapshot_identifier       = "${local.name}-final"
  copy_tags_to_snapshot           = true
  performance_insights_enabled    = true
  enabled_cloudwatch_logs_exports = ["postgresql"]
}

# --- Application secrets. Values are set outside Terraform (console or CLI, see README), so they are not in state.
resource "aws_secretsmanager_secret" "ai_api_key" {
  name        = "${local.name}/ai-api-key"
  description = "Model provider API key for the Application Desk service (AI_API_KEY)"
}

resource "aws_secretsmanager_secret" "cognito_client_secret" {
  name        = "${local.name}/cognito-client-secret"
  description = "Client secret of the Cognito app client (COGNITO_CLIENT_SECRET)"
}

# The Cognito client secret is only known after the client exists; it is copied into Secrets Manager here.
# Keep the Terraform state bucket encrypted and private: this one value does pass through state.
resource "aws_secretsmanager_secret_version" "cognito_client_secret" {
  secret_id     = aws_secretsmanager_secret.cognito_client_secret.id
  secret_string = aws_cognito_user_pool_client.web.client_secret
}
