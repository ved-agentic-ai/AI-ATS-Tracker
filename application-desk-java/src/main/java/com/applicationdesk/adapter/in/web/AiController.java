package com.applicationdesk.adapter.in.web;

import com.applicationdesk.adapter.out.llm.ModelConnectionService;
import com.applicationdesk.application.ai.AiCallTrace;
import com.applicationdesk.application.port.in.RelayCompletionUseCase;
import com.applicationdesk.application.port.out.AiTraceRepository;
import com.applicationdesk.application.port.out.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Model connection (F-AI-01) and AI activity (F-AI-02). The UI calls {@code /detect} when Settings opens: if Claude
 * Code is installed and nothing is connected, it asks "Connect to the Claude account on this computer?" and, on yes,
 * calls {@code /connect} with {@code CLAUDE_CODE}.
 */
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI connection")
public class AiController {

    private final ModelConnectionService connections;
    private final AiTraceRepository traces;
    private final CurrentUser user;
    private final RelayCompletionUseCase relay;

    public AiController(ModelConnectionService connections, AiTraceRepository traces, CurrentUser user, RelayCompletionUseCase relay) {
        this.connections = connections;
        this.traces = traces;
        this.user = user;
        this.relay = relay;
    }

    /**
     * F-AI-03: one model call prepared by the browser app (its {@code window.claude.sample} when served from here).
     * Body: {@code {"promptId":"cv.tailor","json":true,"input":[{"role":"user","content":"..."}]}}. Answer:
     * {@code text} (always) and {@code json} (parsed, for JSON requests), plus the traced prompt ref.
     */
    @PostMapping("/complete")
    @Operation(summary = "Run a browser-prepared prompt on the connected model (traced, contract-checked when registered)")
    public RelayCompletionUseCase.Result complete(@RequestBody RelayCompletionUseCase.Command command) {
        return relay.complete(command);
    }

    @GetMapping("/status")
    public ModelConnectionService.Status status() {
        return connections.status();
    }

    @GetMapping("/detect")
    @Operation(summary = "What can be connected on this machine (Claude Code login, keys in the environment)")
    public ModelConnectionService.Detection detect() {
        return connections.detect();
    }

    @PostMapping("/connect")
    @Operation(summary = "Connect a provider: ANTHROPIC, OPENAI_COMPATIBLE, CLAUDE_CODE or DEMO. Keys stay in memory.")
    public ModelConnectionService.Status connect(@RequestBody ModelConnectionService.ConnectRequest r) {
        return connections.connect(r);
    }

    @PostMapping("/disconnect")
    public ModelConnectionService.Status disconnect() {
        return connections.disconnect();
    }

    @PostMapping("/test")
    public Map<String, String> test() {
        return Map.of("answer", connections.test(), "model", connections.status().description());
    }

    @GetMapping("/traces")
    @Operation(summary = "Recent model calls: prompt id@version, duration, sizes, outcome, contract issues")
    public List<AiCallTrace> traces(@RequestParam(defaultValue = "20") int limit) {
        return traces.recent(user.id(), limit);
    }
}
