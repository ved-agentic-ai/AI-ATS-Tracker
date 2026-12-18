/**
 * Domain model: the nouns of the business (CV, cover letter, application, fit assessment, project note).
 *
 * <p>Rules for this package (enforced by {@code ArchitectureTest}):
 * <ul>
 *   <li>No framework imports: no Spring, no JPA, no Jackson. The model must be usable from any adapter.</li>
 *   <li>Value objects are immutable {@code record}s whose compact constructors normalise {@code null}s, so
 *       callers never need null checks for lists (the Java equivalent of {@code normCV()} in the browser app).</li>
 *   <li>The aggregate root {@link com.applicationdesk.domain.model.JobApplication} guards its own invariants.</li>
 * </ul>
 * Shapes follow {@code ApplicationDesk/specs/DATA_MODEL.md} and {@code specs/schemas}.
 */
package com.applicationdesk.domain.model;
