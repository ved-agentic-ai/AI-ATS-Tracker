package com.applicationdesk.application.prompt;

/** Prompt ids as constants, so a typo is a compile error instead of a runtime "Unknown prompt". */
public final class PromptIds {
    private PromptIds() {
    }

    public static final String RULES_TRUTH = "rules.truth";
    public static final String RULES_LANGUAGE_SHORT = "rules.language-short";
    public static final String RULES_LANGUAGE_NOTE = "rules.language-note";
    public static final String KB_EVIDENCE = "kb.evidence";
    public static final String CV_TAILOR = "cv.tailor";
    public static final String LETTER_WRITE = "letter.write";
    public static final String FIT_ASSESS = "fit.assess";
    public static final String FIT_GAP_ANSWER = "fit.gap-answer";
    public static final String REPLY_DRAFT = "reply.draft";
    public static final String POSTING_TRANSLATE = "posting.translate";
    public static final String IMPROVE_SUGGEST = "improve.suggest";
    public static final String CV_IMPORT = "cv.import";
    public static final String CHAT_APPLICATION = "chat.application";
    public static final String CHAT_HISTORY = "chat.history";
    public static final String CONNECTION_TEST = "connection.test";
    // Advanced RAG (Phase 2)
    public static final String RAG_RERANK = "rag.rerank";
    public static final String RAG_MULTI_QUERY = "rag.multi-query";
    // RAG evaluation (RAGAS-style LLM judges)
    public static final String EVAL_FAITHFULNESS = "eval.faithfulness";
    public static final String EVAL_ANSWER_QUESTIONS = "eval.answer-questions";
    public static final String EVAL_CONTEXT_RELEVANCE = "eval.context-relevance";
    public static final String EVAL_CONTEXT_RECALL = "eval.context-recall";
}
