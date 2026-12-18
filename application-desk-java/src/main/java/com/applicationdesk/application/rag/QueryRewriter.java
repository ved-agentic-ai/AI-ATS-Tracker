package com.applicationdesk.application.rag;

import java.util.List;

/** Produces alternative phrasings of a query (multi-query retrieval). */
public interface QueryRewriter {
    /** @return extra queries (the original is always searched too); empty when rewriting fails or is pointless */
    List<String> rewrite(String query);
}
