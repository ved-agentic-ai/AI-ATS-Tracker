package com.applicationdesk.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.adapter.out.llm.ClaudeCodeLocator;
import com.applicationdesk.adapter.out.llm.ClaudeCodeLocatorAccess;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Finding the Claude Code CLI like a terminal does, on Windows and Unix (fake environments, real temp files). */
class ClaudeCodeLocatorTest {

    @Test
    @DisplayName("Windows npm install: claude.cmd on PATH is found and started through cmd.exe /c")
    void windowsNpmCmd() throws Exception {
        Path npm = Files.createTempDirectory("npm");
        Path cmd = Files.writeString(npm.resolve("claude.cmd"), "@echo off");
        var env = new ClaudeCodeLocator.Env(true, "C:\\Windows;" + npm, ".COM;.EXE;.BAT;.CMD", "C:\\nobody", null, null);
        assertEquals(List.of("cmd.exe", "/c", cmd.toAbsolutePath().toString()), ClaudeCodeLocatorAccess.command("claude", env));
    }

    @Test
    @DisplayName("Windows native install: ~/.local/bin/claude.exe is found even when it is not on PATH")
    void windowsNativeNotOnPath() throws Exception {
        Path home = Files.createTempDirectory("home");
        Files.createDirectories(home.resolve(".local/bin"));
        Path exe = Files.writeString(home.resolve(".local/bin/claude.exe"), "MZ");
        var env = new ClaudeCodeLocator.Env(true, "C:\\Windows", null, home.toString(), null, null);
        assertEquals(List.of(exe.toAbsolutePath().toString()), ClaudeCodeLocatorAccess.command("claude", env));
    }

    @Test
    @DisplayName("Unix: an executable on PATH wins; nothing found falls back to the plain name")
    void unix() throws Exception {
        Path bin = Files.createTempDirectory("bin");
        Path cli = Files.writeString(bin.resolve("claude"), "#!/bin/sh");
        assertTrue(cli.toFile().setExecutable(true));
        var env = new ClaudeCodeLocator.Env(false, "/nope:" + bin, null, "/nobody", null, null);
        assertEquals(List.of(cli.toAbsolutePath().toString()), ClaudeCodeLocatorAccess.command("claude", env));
        var empty = new ClaudeCodeLocator.Env(false, "/nope", null, "/nobody", null, null);
        assertEquals(List.of("claude"), ClaudeCodeLocatorAccess.command("claude", empty));
    }
}
