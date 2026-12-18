package com.applicationdesk.application.port.out;

import com.applicationdesk.application.ai.AiCallTrace;
import java.util.List;

/** Durable trace of model calls (observability, NFR-OBS-01). */
public interface AiTraceRepository {
    void record(AiCallTrace trace);

    List<AiCallTrace> recent(String ownerId, int limit);
}
