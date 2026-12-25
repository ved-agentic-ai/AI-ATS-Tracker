# ADR-J012: Amazon Cognito, ECS Fargate and Terraform for the cloud deployment

- **Status:** Accepted
- **Date:** 2026-12-18

## Context

The service needed sign-in, a production runtime and reproducible infrastructure, with a small team and no Kubernetes expertise assumed.

## Decision

- **Identity:** Amazon Cognito. Browsers use the hosted UI (OIDC authorization-code flow, Spring `oauth2Login`, HTTP-only session cookie, CSRF cookie for the SPA); API clients send Cognito access tokens (Spring resource server). The owner id is the token's `sub`. `app.security.mode=local` keeps laptop use sign-in free.
- **Runtime:** ECS Fargate behind an ALB with AWS WAF; RDS PostgreSQL with an RDS-managed master password; secrets injected by ECS from Secrets Manager; deployment circuit breaker with rollback; CPU target tracking.
- **IaC:** Terraform (one root module in `deploy/aws`, S3 state with native locking), because it is the most common IaC in job postings and reviews well in a pull request; the same files run locally and in GitHub Actions via an OIDC role.

## Consequences

- No servers or clusters to patch; rolling deploys without downtime; no long-lived AWS keys anywhere.
- The OIDC login keeps state in the server session, so the target group uses sticky sessions. Spring Session JDBC removes that need (Phase 3b).
- The Cognito client secret passes through Terraform state (encrypted, private bucket). The database password and model key never do.
- AdministratorAccess on the deploy role is broad; its trust policy limits it to this repository's main branch and production environment. A permissions boundary is recommended for shared accounts.
