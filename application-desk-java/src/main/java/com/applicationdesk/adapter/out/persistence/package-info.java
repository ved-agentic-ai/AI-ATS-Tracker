/**
 * Persistence adapter: Spring Data JPA on H2 (local) or PostgreSQL / Amazon RDS (cloud). Schema owned by Flyway
 * ({@code db/migration}). Aggregates are stored as a row of indexed columns (owner, status, company, dates) plus JSON
 * text columns for nested value objects (CV, letter, fit, messages), which mirrors the document model of the browser
 * app and keeps the schema stable as documents evolve. Every query is scoped by {@code owner_id}.
 */
package com.applicationdesk.adapter.out.persistence;
