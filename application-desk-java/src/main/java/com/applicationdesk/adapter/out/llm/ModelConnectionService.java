package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import com.applicationdesk.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Decides and changes which model the service uses (F-AI-01), and finds the local Claude Code login.
 *
 * <h2>Start-up decision (first match wins)</h2>
 * <ol>
 *   <li>{@code app.ai.provider} is configured → use it.</li>
 *   <li>An {@code ANTHROPIC_API_KEY} / {@code OPENAI_API_KEY} is present → use that provider.</li>
 *   <li>The Claude Code CLI is installed and logged in → connect automatically only when
 *       {@code app.ai.claude-code.auto-connect=always}; with the default {@code ask}, the UI shows
 *       "Claude Code was found on this computer. Connect?" and the user decides.</li>
 *   <li>Otherwise nothing is connected; requests answer "connect a model" (HTTP 503) until the user does so.</li>
 * </ol>
 * API keys entered at runtime are kept in memory only (never written to the database or logs).
 */
public class ModelConnectionService {

    private static final Logger log = LoggerFactory.getLogger(ModelConnectionService.class);

    /** {@code claudeCodePath}: where the CLI was found (shown in Settings so a wrong install is easy to spot). */
    public record Detection(boolean claudeCodeInstalled, String claudeCodeVersion, boolean anthropicKeyInEnv, boolean openAiKeyInEnv,
                            String autoConnect, String claudeCodePath) {
    }

    public record Status(boolean connected, String provider, String model, String description) {
    }

    public record ConnectRequest(ProviderType provider, String apiKey, String model, String baseUrl) {
    }

    private final RoutingLanguageModel router;
    private final AppProperties props;
    private final ObjectMapper mapper;
    private volatile String activeModel = "";

    public ModelConnectionService(RoutingLanguageModel router, AppProperties props, ObjectMapper mapper) {
        this.router = router;
        this.props = props;
        this.mapper = mapper;
    }

    /** Called once at start-up (see {@code AiConfig}). */
    public void connectOnStartup() {
        AppProperties.Ai ai = props.ai();
        try {
            if (ai.provider() != null && !ai.provider().isBlank()) {
                connect(new ConnectRequest(parse(ai.provider()), ai.apiKey(), ai.model(), ai.baseUrl()));
            } else if (env("ANTHROPIC_API_KEY").isPresent()) {
                connect(new ConnectRequest(ProviderType.ANTHROPIC, env("ANTHROPIC_API_KEY").get(), ai.model(), null));
            } else if (env("OPENAI_API_KEY").isPresent()) {
                connect(new ConnectRequest(ProviderType.OPENAI_COMPATIBLE, env("OPENAI_API_KEY").get(), ai.model(), env("OPENAI_BASE_URL").orElse(null)));
            } else if ("always".equalsIgnoreCase(ai.claudeCode().autoConnect()) && detect().claudeCodeInstalled()) {
                connect(new ConnectRequest(ProviderType.CLAUDE_CODE, null, ai.claudeCode().model(), null));
            }
        } catch (RuntimeException e) {
            log.warn("No model connected at start-up: {}", e.getMessage());
        }
        log.info("AI model: {}", router.describe());
    }

    /** What is available on this machine (no secrets are returned, only whether they exist). */
    public Detection detect() {
        String version = claudeCodeVersion().orElse(null);
        String where = ClaudeCodeLocator.find(props.ai().claudeCode().executable()).map(Object::toString).orElse(null);
        return new Detection(version != null, version, env("ANTHROPIC_API_KEY").isPresent(), env("OPENAI_API_KEY").isPresent(),
                props.ai().claudeCode().autoConnect(), where);
    }

    public Status status() {
        return new Status(router.connected(), router.activeType() == null ? null : router.activeType().name(), activeModel, router.describe());
    }

    /** Connect a provider. For key-based providers the key may come from the request or the environment. */
    public Status connect(ConnectRequest r) {
        if (r == null || r.provider() == null) {
            throw new IllegalArgumentException("Choose a provider");
        }
        Duration timeout = props.ai().timeout();
        LanguageModel model = switch (r.provider()) {
            case ANTHROPIC -> {
                String key = firstNonBlank(r.apiKey(), env("ANTHROPIC_API_KEY").orElse(null), props.ai().apiKey());
                requireKey(key, "Anthropic");
                yield new AnthropicMessagesModel(http("https://api.anthropic.com", timeout), key, orDefault(r.model(), "claude-sonnet-5-5"));
            }
            case OPENAI_COMPATIBLE -> {
                String base = orDefault(firstNonBlank(r.baseUrl(), props.ai().baseUrl()), "https://api.openai.com/v1");
                String key = firstNonBlank(r.apiKey(), env("OPENAI_API_KEY").orElse(null), props.ai().apiKey());
                if (!isLocal(base)) {
                    requireKey(key, "This provider");
                }
                yield new OpenAiCompatibleModel(http(base.replaceAll("/+$", ""), timeout), key, orDefault(r.model(), "gpt-4o-mini"), label(base));
            }
            case CLAUDE_CODE -> {
                if (claudeCodeVersion().isEmpty()) {
                    throw new AiException(AiErrorCode.NO_AI, "Claude Code was not found. Install it, run `claude` once to log in, "
                            + "or set CLAUDE_CODE_PATH to the full path of claude (.exe or .cmd).");
                }
                yield new ClaudeCodeCliModel(props.ai().claudeCode().executable(), firstNonBlank(r.model(), props.ai().claudeCode().model()), timeout, mapper);
            }
            case DEMO -> new DemoModel();
        };
        router.use(r.provider(), model);
        activeModel = r.model() == null ? "" : r.model();
        log.info("Connected AI model: {}", model.describe());
        return status();
    }

    public Status disconnect() {
        router.disconnect();
        activeModel = "";
        return status();
    }

    /** Smallest round trip that proves the connection works (Settings: Test connection). */
    public String test() {
        return router.complete(LanguageModel.Request.single("Reply with the single word OK.", false)).strip();
    }

    /** {@code claude --version}, if the CLI is installed. Short timeout: this runs when Settings opens. */
    Optional<String> claudeCodeVersion() {
        try {
            List<String> cmd = new java.util.ArrayList<>(ClaudeCodeLocator.command(props.ai().claudeCode().executable()));
            cmd.add("--version");
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            if (!p.waitFor(15, TimeUnit.SECONDS)) { // first start of the CLI (and cmd.exe) can be slow on Windows
                p.destroyForcibly();
                return Optional.empty();
            }
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            return p.exitValue() == 0 ? Optional.of(out.isEmpty() ? "installed" : out) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static RestClient http(String baseUrl, Duration timeout) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    static ProviderType parse(String s) {
        return switch (s.trim().toLowerCase(Locale.ROOT).replace('_', '-')) {
            case "anthropic" -> ProviderType.ANTHROPIC;
            case "openai", "openai-compatible", "gemini", "openrouter", "ollama", "custom" -> ProviderType.OPENAI_COMPATIBLE;
            case "claude-code", "claudecode" -> ProviderType.CLAUDE_CODE;
            case "demo" -> ProviderType.DEMO;
            default -> throw new IllegalArgumentException("Unknown provider " + s);
        };
    }

    private static String label(String base) {
        String b = base.toLowerCase(Locale.ROOT);
        if (b.contains("openai.com")) return "OpenAI";
        if (b.contains("googleapis")) return "Google Gemini";
        if (b.contains("openrouter")) return "OpenRouter";
        if (b.contains("localhost:11434") || b.contains("127.0.0.1:11434")) return "Ollama";
        return "OpenAI-compatible";
    }

    private static boolean isLocal(String base) {
        return base.contains("localhost") || base.contains("127.0.0.1");
    }

    private static void requireKey(String key, String who) {
        if (key == null || key.isBlank()) {
            throw new AiException(AiErrorCode.BAD_KEY, who + " needs an API key");
        }
    }

    private static Optional<String> env(String name) {
        return Optional.ofNullable(System.getenv(name)).filter(s -> !s.isBlank());
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    private static String orDefault(String v, String d) {
        return v == null || v.isBlank() ? d : v;
    }
}
