/**
 * Driving (inbound) ports: the use cases the outside world may invoke. Controllers depend on these interfaces,
 * not on service classes (Interface Segregation + Dependency Inversion): each controller sees only the operations
 * it needs, and a use case can be re-implemented (e.g. asynchronously) without touching the web layer.
 * Requirement ids refer to {@code ApplicationDesk/specs/SPEC.md}.
 */
package com.applicationdesk.application.port.in;
