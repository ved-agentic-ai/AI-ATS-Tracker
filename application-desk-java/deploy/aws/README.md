# Deploying Application Desk to AWS

Terraform for the whole production stack. Architecture and the release pipeline as diagrams:
[`specs/JAVA_ARCHITECTURE.md` §14](../../specs/JAVA_ARCHITECTURE.md#14-aws-deployment-terraform-deployaws).

| File | Creates |
|---|---|
| `network.tf` | VPC over 2 AZs, public subnets (ALB, NAT), private subnets (tasks, DB), S3 gateway endpoint, security groups (internet → ALB 443 → tasks 8080 → DB 5432, nothing else) |
| `alb.tf` | Load balancer (TLS 1.2+, HTTP→HTTPS redirect, sticky sessions), optional Route 53 alias, AWS WAF (AWS managed rules + per-IP rate limit) |
| `ecs.tf` | Fargate cluster with Container Insights, task definition (config as env vars, secrets from Secrets Manager), service with circuit-breaker rollback, CPU autoscaling 2–6 |
| `data.tf` | ECR (immutable tags, scan on push, keep 30), RDS PostgreSQL 16 (encrypted, Multi-AZ, RDS-managed password, TLS only, 14-day backups, deletion protection), app secrets |
| `cognito.tf` | User pool (invite-only, optional TOTP MFA), hosted UI domain, confidential web client |
| `iam.tf` | Task execution role (pull, logs, read the 4 secrets) and an empty task role |
| `monitoring.tf` | Log group (30 days), SNS topic, alarms: 5xx, unhealthy tasks, p95 latency, DB CPU, DB free storage, AI call failures |
| `github.tf` | GitHub OIDC provider and deploy role, limited to this repository's main branch / production environment |

## First deployment (once, from your machine)

Needs: AWS CLI logged in to the target account, Terraform ≥ 1.10, Docker, an ACM certificate for your domain in the
same region.

```bash
cd application-desk-java/deploy/aws
cp backend.hcl.example backend.hcl            # S3 bucket for the state (create it once: private, versioned, encrypted)
cp terraform.tfvars.example terraform.tfvars  # domain, certificate ARN, Cognito prefix, GitHub repo, alarm e-mail
terraform init -backend-config=backend.hcl

# 1. Registry first, so there is an image to run
terraform apply -target=aws_ecr_repository.app
REPO=$(terraform output -raw ecr_repository_url)
aws ecr get-login-password | docker login --username AWS --password-stdin "${REPO%/*}"
TAG=$(git rev-parse --short=12 HEAD)
docker build -f ../../Dockerfile -t "$REPO:$TAG" ../../..   # build context = repository root
docker push "$REPO:$TAG"

# 2. Everything else
terraform apply -var image_tag=$TAG

# 3. The model key (never in Terraform): the service reads it at start
aws secretsmanager put-secret-value --secret-id "$(terraform output -raw ai_api_key_secret)" --secret-string 'sk-ant-...'
aws ecs update-service --cluster "$(terraform output -raw ecs_cluster)" --service "$(terraform output -raw ecs_service)" --force-new-deployment

# 4. Invite yourself (the pool is invite-only)
aws cognito-idp admin-create-user --user-pool-id "$(terraform output -raw cognito_user_pool_id)" --username you@example.com
```

Point your domain at `load_balancer_dns` (or set `route53_zone_id` and Terraform does it), open `app_url`, sign in.
The full Application Desk app opens; your data is stored in RDS under your Cognito user.

## Later deployments (GitHub Actions)

Set these repository **variables** (no secrets needed, thanks to OIDC): `AWS_REGION`, `AWS_DEPLOY_ROLE_ARN`
(output `github_deploy_role_arn`), `TF_STATE_BUCKET`, `TF_STATE_KEY`, `TF_VARS` (the content of `terraform.tfvars`).
Create a GitHub environment named `production` (add yourself as required reviewer). Then push a tag:

```bash
git tag v2.3.0 && git push origin v2.3.0
```

`deploy.yml` tests everything, pushes the image tagged with the commit SHA, runs `terraform plan/apply`, waits until
ECS reports the service stable and runs a smoke test. A deploy whose tasks fail their health checks is rolled back by
ECS automatically.

## Operations

| Task | How |
|---|---|
| Logs | CloudWatch Logs `/ecs/appdesk-prod` (JSON, ECS format). Logs Insights: `fields @timestamp, message \| filter level = "WARN"` |
| AI failures | Alarm `appdesk-prod-ai-failures`; `GET /api/ai/traces` in the app shows the failing prompt id@version |
| Roll back | Re-run the workflow on the previous tag, or `terraform apply -var image_tag=<previous sha>` |
| Rotate the model key | `put-secret-value` as above, then `--force-new-deployment` |
| DB password | Rotated by RDS in Secrets Manager; new tasks pick it up (force a deployment after rotation) |
| Restore the database | RDS point-in-time restore (14 days) to a new instance, then switch `DATABASE_URL` |
| Scale | `min_count` / `max_count` / `task_cpu` / `task_memory` variables |

## Rough monthly cost (eu-north-1, prod defaults)

ALB ~ $20, NAT gateway ~ $35 + traffic, 2 Fargate tasks (1 vCPU / 2 GB) ~ $70, RDS db.t4g.small Multi-AZ ~ $55,
WAF ~ $10, CloudWatch / Secrets Manager / ECR a few dollars. About **$190/month** before model usage. For a personal
deployment: `db_multi_az = false`, `desired_count = min_count = 1`, `db_instance_class = "db.t4g.micro"` → about $90.

## Security notes

- Secrets: the DB password is generated and rotated by RDS; the model key is set by hand in Secrets Manager; neither
  is in Terraform state, the image, the task definition or logs. The Cognito client secret is in state: keep the state
  bucket private and encrypted.
- Network: only the ALB is public; tasks and DB have no public IPs; DB accepts TLS only, from the tasks only.
- Identity: invite-only user pool, optional TOTP MFA, owner id = token `sub`, every query owner-scoped.
- Claude Code (local CLI login) is not available in the cloud (`auto-connect: never` in the `aws` profile): use an API key.
