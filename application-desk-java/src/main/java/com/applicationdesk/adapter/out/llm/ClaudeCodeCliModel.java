package com.applicationdesk.adapter.out.llm;

import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Uses the <b>Claude Code CLI</b> already logged in on this machine, so a person who runs the service locally can
 * use their own Claude account with no API key ("connect to my local Claude profile").
 *
 * <p>How it works: the prompt is written to {@code claude -p --output-format json} on standard input; the CLI answers
 * with a JSON object whose {@code result} field holds the text. Notes:
 * <ul>
 *   <li><b>Local only.</b> It runs as the OS user of the service; on AWS use an API key or Bedrock instead.</li>
 *   <li><b>Sandboxed working directory.</b> The process starts in an empty temporary folder, so it cannot read the
 *       service's or the user's files.</li>
 *   <li><b>Single prompt.</b> Print mode takes one prompt, so a multi-turn chat is flattened into one transcript.</li>
 *   <li><b>Bounded.</b> A timeout kills the process; output is capped.</li>
 * </ul>
 */
public class ClaudeCodeCliModel implements LanguageModel {

    private static final int MAX_OUTPUT_BYTES = 4 * 1024 * 1024;
    private final String executable;
    private final String model;
    private final Duration timeout;
    private final ObjectMapper mapper;

    public ClaudeCodeCliModel(String executable, String model, Duration timeout, ObjectMapper mapper) {
        this.executable = executable;
        this.model = model;
        this.timeout = timeout;
        this.mapper = mapper;
    }

    @Override
    public String complete(Request request) {
        // Resolved like a terminal would (claude.cmd / ~/.local/bin on Windows): see ClaudeCodeLocator.
        List<String> cmd = new ArrayList<>(ClaudeCodeLocator.command(executable));
        cmd.addAll(List.of("-p", "--output-format", "json"));
        if (model != null && !model.isBlank()) {
            cmd.addAll(List.of("--model", model));
        }
        Path workDir = null;
        Process p = null;
        try {
            workDir = Files.createTempDirectory("appdesk-claude-");
            ProcessBuilder pb = new ProcessBuilder(cmd).directory(workDir.toFile()).redirectErrorStream(false);
            // "Your Claude login" means the CLI's own login. The service's API keys are not passed on: the CLI would
            // otherwise prefer them over the login (and a key meant for the service should not leak to a child process).
            pb.environment().keySet().removeIf(k -> k.equalsIgnoreCase("ANTHROPIC_API_KEY") || k.equalsIgnoreCase("AI_API_KEY")
                    || k.equalsIgnoreCase("ANTHROPIC_AUTH_TOKEN"));
            p = pb.start();
            Process proc = p;
            CompletableFuture<byte[]> out = CompletableFuture.supplyAsync(() -> readCapped(proc));
            CompletableFuture<byte[]> err = CompletableFuture.supplyAsync(() -> readStderr(proc));
            try (OutputStream in = p.getOutputStream()) {
                in.write(transcript(request).getBytes(StandardCharsets.UTF_8));
            } catch (IOException brokenPipe) {
                // The CLI exited before reading the prompt (e.g. not logged in); its exit code and stderr explain why.
            }
            if (!p.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                p.destroyForcibly();
                throw new AiException(AiErrorCode.TIMEOUT, "Claude Code did not answer within " + timeout.toSeconds() + " s");
            }
            String stdout = new String(out.join(), StandardCharsets.UTF_8);
            if (p.exitValue() != 0) {
                throw failure(p.exitValue(), stdout, new String(err.join(), StandardCharsets.UTF_8), cmd);
            }
            return parse(stdout);
        } catch (IOException e) {
            throw new AiException(AiErrorCode.NO_AI, "Claude Code could not be started (" + executable + "): " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (p != null) {
                p.destroyForcibly();
            }
            throw new AiException(AiErrorCode.CANCELLED, null, e);
        } finally {
            deleteQuietly(workDir);
        }
    }

    /**
     * Turns a non-zero exit into an error the user can act on. With {@code --output-format json} the CLI often reports
     * the problem as a JSON object on stdout whose {@code result} says what happened ("Not logged in · Please run
     * /login", "Invalid API key", ...); that sentence is shown, not the whole JSON. The message also names the CLI
     * that was run, so a second, logged-out installation is easy to spot.
     */
    public AiException failure(int exit, String stdout, String stderr, List<String> cmd) {
        String detail = null;
        try {
            JsonNode n = envelope(stdout);
            if (n.hasNonNull("result") && !n.get("result").asText().isBlank()) {
                detail = n.get("result").asText();
            }
        } catch (IOException notJson) {
            // fall through to stderr / raw output
        }
        if (detail == null) {
            detail = !stderr.isBlank() ? stderr : stdout;
        }
        String low = detail.toLowerCase(java.util.Locale.ROOT);
        boolean login = low.contains("login") || low.contains("log in") || low.contains("api key") || low.contains("auth")
                || low.contains("credential") || low.contains("unauthorized");
        int flags = cmd.indexOf("-p");
        String which = flags > 0 ? String.join(" ", cmd.subList(0, flags)) : cmd.get(0); // the launcher, without arguments
        return new AiException(login ? AiErrorCode.BAD_KEY : AiErrorCode.PROVIDER_ERROR,
                "Claude Code (" + which + ") exited with " + exit + ": " + abbreviate(detail.strip()));
    }

    /** Extracts the answer text from the CLI's JSON envelope. */
    public String parse(String stdout) {
        try {
            JsonNode n = envelope(stdout);
            if (n.path("is_error").asBoolean(false)) {
                String result = n.path("result").asText();
                String low = result.toLowerCase(java.util.Locale.ROOT);
                // "Invalid API key · Please run /login", "Not logged in", OAuth expiry → the user must log in again
                AiErrorCode code = low.contains("login") || low.contains("api key") || low.contains("auth") || low.contains("credit")
                        ? AiErrorCode.BAD_KEY : AiErrorCode.PROVIDER_ERROR;
                throw new AiException(code, "Claude Code reported an error: " + abbreviate(result));
            }
            if (!n.has("result")) {
                throw new AiException(AiErrorCode.PROVIDER_ERROR, "Unexpected Claude Code output");
            }
            return n.get("result").asText();
        } catch (IOException e) {
            throw new AiException(AiErrorCode.PROVIDER_ERROR, "Claude Code output was not JSON: " + abbreviate(stdout), e);
        }
    }

    /**
     * The JSON result object. Normally stdout is exactly that object, but on some systems (Windows terminals, npm
     * shims, update notices) a warning line is printed first; then the last line that is a JSON object is used.
     */
    private JsonNode envelope(String stdout) throws IOException {
        String all = stdout.strip();
        try {
            return mapper.readTree(all);
        } catch (IOException whole) {
            String[] lines = all.split("\\R");
            for (int i = lines.length - 1; i >= 0; i--) {
                String line = lines[i].strip();
                if (line.startsWith("{")) {
                    try {
                        return mapper.readTree(line);
                    } catch (IOException ignored) {
                        // keep looking
                    }
                }
            }
            throw whole;
        }
    }

    /** Print mode takes one prompt: earlier turns become a labelled transcript before the latest message. */
    static String transcript(Request r) {
        List<Turn> t = r.turns();
        if (t.size() == 1) {
            return t.get(0).content();
        }
        String earlier = t.subList(0, t.size() - 1).stream()
                .map(x -> ("assistant".equals(x.role()) ? "Assistant: " : "User: ") + x.content()).collect(Collectors.joining("\n\n"));
        return "Conversation so far:\n\n" + earlier + "\n\nReply to the user's latest message:\n\n" + t.get(t.size() - 1).content();
    }

    @Override
    public String describe() {
        return "Claude Code (local login)" + (model == null || model.isBlank() ? "" : " · " + model);
    }

    private static byte[] readCapped(Process p) {
        try {
            return p.getInputStream().readNBytes(MAX_OUTPUT_BYTES);
        } catch (IOException e) {
            return new byte[0];
        }
    }

    private static byte[] readStderr(Process p) {
        try {
            return p.getErrorStream().readNBytes(64 * 1024);
        } catch (IOException e) {
            return new byte[0];
        }
    }

    private static String abbreviate(String s) {
        return s == null ? "" : s.length() > 300 ? s.substring(0, 300) + "…" : s;
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (var files = Files.walk(dir)) {
            files.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
        } catch (IOException ignored) {
            // temp folder; the OS cleans it eventually
        }
    }
}
