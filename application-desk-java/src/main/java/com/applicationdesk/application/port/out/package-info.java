/**
 * Driven (outbound) ports: what the application needs from the outside world, expressed in its own terms.
 * Adapters in {@code com.applicationdesk.adapter.out} implement them (Dependency Inversion: the core owns the
 * interfaces; databases, model providers and clocks plug in). Swapping H2 for RDS PostgreSQL, or the Anthropic API
 * for Claude Code or Amazon Bedrock, touches no business code.
 */
package com.applicationdesk.application.port.out;
