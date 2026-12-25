package com.applicationdesk.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.adapter.out.llm.ClaudeCodeCliModel;
import com.applicationdesk.application.ai.AiErrorCode;
import com.applicationdesk.application.ai.AiException;
import com.applicationdesk.application.port.out.LanguageModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The local Claude Code adapter, tested against a stand-in CLI script (no real login needed). */
class ClaudeCodeCliModelTest {

    private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");

    @Test
    @DisplayName("sends the prompt on stdin and returns the 'result' of the CLI's JSON envelope")
    void roundTrip() throws Exception {
        if (WINDOWS) {
            return; // the stand-in CLI is a POSIX shell script
        }
        Path cli = script("#!/bin/sh\nread -r line\nprintf '{\"type\":\"result\",\"is_error\":false,\"result\":\"echo: %s\"}' \"$line\"\n");
        var model = new ClaudeCodeCliModel(cli.toString(), "", Duration.ofSeconds(20), new ObjectMapper());
        assertEquals("echo: hello", model.complete(LanguageModel.Request.single("hello", false)));
        assertTrue(model.describe().startsWith("Claude Code"));
    }

    @Test
    @DisplayName("a non-zero exit mentioning login is reported as BAD_KEY")
    void notLoggedIn() throws Exception {
        if (WINDOWS) {
            return;
        }
        Path cli = script("#!/bin/sh\necho 'Please run /login' >&2\nexit 1\n");
        var model = new ClaudeCodeCliModel(cli.toString(), "", Duration.ofSeconds(20), new ObjectMapper());
        assertEquals(AiErrorCode.BAD_KEY, assertThrows(AiException.class, () -> model.complete(LanguageModel.Request.single("x", false))).code());
    }

    @Test
    @DisplayName("a missing executable is NO_AI, not a crash")
    void missingCli() {
        var model = new ClaudeCodeCliModel("/no/such/claude-cli", "", Duration.ofSeconds(5), new ObjectMapper());
        assertEquals(AiErrorCode.NO_AI, assertThrows(AiException.class, () -> model.complete(LanguageModel.Request.single("x", false))).code());
    }

    @Test
    @DisplayName("multi-turn chats are flattened into one labelled transcript")
    void transcript() throws Exception {
        var m = ClaudeCodeCliModel.class.getDeclaredMethod("transcript", LanguageModel.Request.class);
        m.setAccessible(true);
        String t = (String) m.invoke(null, new LanguageModel.Request(List.of(LanguageModel.Turn.user("ctx"),
                LanguageModel.Turn.assistant("ok"), LanguageModel.Turn.user("question?")), false, 100));
        assertTrue(t.contains("User: ctx") && t.contains("Assistant: ok") && t.endsWith("question?"), t);
    }

    private static Path script(String body) throws Exception {
        Path f = Files.createTempFile("fake-claude", ".sh");
        Files.writeString(f, body);
        Files.setPosixFilePermissions(f, PosixFilePermissions.fromString("rwx------"));
        return f;
    }

    @Test
    @DisplayName("a warning line before the JSON result is skipped; login errors are reported as BAD_KEY")
    void noisyOutputAndLogin() {
        var model = new ClaudeCodeCliModel("claude", "", Duration.ofSeconds(5), new ObjectMapper());
        assertEquals("OK", model.parse("npm notice: a new version is available\n{\"type\":\"result\",\"is_error\":false,\"result\":\"OK\"}\n"));
        var e = org.junit.jupiter.api.Assertions.assertThrows(com.applicationdesk.application.ai.AiException.class,
                () -> model.parse("{\"is_error\":true,\"result\":\"Invalid API key · Please run /login\"}"));
        assertEquals(com.applicationdesk.application.ai.AiErrorCode.BAD_KEY, e.code());
    }

    @Test
    @DisplayName("non-zero exit with a JSON envelope: the result sentence is reported, with the CLI path")
    void failureShowsResultSentence() {
        var model = new ClaudeCodeCliModel("claude", "", Duration.ofSeconds(5), new ObjectMapper());
        String out = "{\"type\":\"result\",\"is_error\":true,\"duration_api_ms\":0,\"usage\":{\"input_tokens\":0},\"result\":\"Not logged in · Please run /login\"}";
        AiException e = model.failure(1, out, "", java.util.List.of("cmd.exe", "/c", "C:/npm/claude.cmd", "-p", "--output-format", "json"));
        assertEquals(AiErrorCode.BAD_KEY, e.code());
        assertEquals("Claude Code (cmd.exe /c C:/npm/claude.cmd) exited with 1: Not logged in · Please run /login", e.getMessage());
        AiException other = model.failure(2, "", "boom", java.util.List.of("/usr/bin/claude", "-p", "--output-format", "json"));
        assertEquals(AiErrorCode.PROVIDER_ERROR, other.code());
        assertTrue(other.getMessage().endsWith("exited with 2: boom"), other.getMessage());
    }
}
