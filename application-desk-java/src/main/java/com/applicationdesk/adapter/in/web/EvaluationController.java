package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.evaluation.RagEvaluationService;
import com.applicationdesk.application.evaluation.RetrievalEvaluator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** RAG evaluation on the built-in golden set (specs/RAG.md §4). */
@RestController
@RequestMapping("/api/evaluation")
@Tag(name = "RAG evaluation")
public class EvaluationController {

    private final RagEvaluationService evaluation;

    public EvaluationController(RagEvaluationService evaluation) {
        this.evaluation = evaluation;
    }

    @GetMapping("/retrieval")
    @Operation(summary = "Retrieval benchmark: BM25 baseline vs. the configured pipeline (hit rate, recall, precision, MRR, nDCG). No model calls.")
    public List<RetrievalEvaluator.Report> retrieval(@RequestParam(defaultValue = "3") int k) {
        return evaluation.retrieval(Math.max(1, Math.min(k, 10)));
    }

    @PostMapping("/rag")
    @Operation(summary = "Full RAG evaluation with RAGAS metrics (faithfulness, answer relevancy, context precision, context recall). "
            + "Calls the connected model: about 5 calls per question; 'limit' caps the questions.")
    public RagEvaluationService.Report rag(@RequestParam(defaultValue = "3") int k, @RequestParam(defaultValue = "5") int limit) {
        return evaluation.full(Math.max(1, Math.min(k, 10)), Math.max(1, Math.min(limit, 50)));
    }
}
