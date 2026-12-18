/**
 * Evaluation of the RAG system (see {@code specs/RAG.md} §4).
 * <ul>
 *   <li>{@link com.applicationdesk.application.evaluation.RetrievalEvaluator}: deterministic retrieval metrics
 *       (hit rate, recall, precision, MRR, nDCG) on the labelled golden set; cheap enough for every build.</li>
 *   <li>{@link com.applicationdesk.application.evaluation.RagasEvaluator}: RAGAS-style generation metrics
 *       (faithfulness, answer relevancy, context precision, context recall) with an LLM judge.</li>
 * </ul>
 */
package com.applicationdesk.application.evaluation;
