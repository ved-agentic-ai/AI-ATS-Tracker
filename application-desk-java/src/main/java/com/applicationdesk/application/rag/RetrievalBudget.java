package com.applicationdesk.application.rag;

import java.util.ArrayList;
import java.util.List;

/**
 * Final selection step shared by all retrievers: take chunks in ranked order, at most {@code k}, while their
 * total cost (title + text) stays within {@code budget}; the best chunk is always kept, and a chunk too big for
 * what is left is skipped so a smaller one can still fit. Same semantics as {@link Bm25Retriever}.
 */
public final class RetrievalBudget {
    private RetrievalBudget() {
    }

    public static List<Chunk> apply(List<Chunk> ranked, int k, int budget) {
        List<Chunk> out = new ArrayList<>();
        int used = 0;
        for (Chunk c : ranked) {
            if (out.size() >= k) {
                break;
            }
            if (used + c.cost() > budget && !out.isEmpty()) {
                continue;
            }
            out.add(c);
            used += c.cost();
        }
        return out;
    }

    /** "No budget": used when an inner retriever only provides candidates for a later stage. */
    public static final int UNLIMITED = Integer.MAX_VALUE / 2;
}
