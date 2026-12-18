package com.applicationdesk.adapter.out.llm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Finds the Claude Code CLI the way a terminal would, so "claude is installed" means the same to the service as to
 * the user.
 *
 * <p>Why this exists: Java's {@link ProcessBuilder} does not use the shell. On Windows it only finds {@code .exe} files
 * on PATH, but the npm install of Claude Code is {@code %APPDATA%\npm\claude.cmd}, and the native installer puts
 * {@code claude.exe} in {@code %USERPROFILE%\.local\bin}, which is often missing from the PATH an IDE or Maven process
 * sees. So {@code new ProcessBuilder("claude")} fails although {@code claude} works in the terminal.
 *
 * <p>Search order: the configured value ({@code CLAUDE_CODE_PATH}) if it is a path; every PATH entry with the Windows
 * extensions (PATHEXT); then the usual install folders. {@code .cmd}/{@code .bat} files are started through
 * {@code cmd.exe /c}. Plain Java, unit-tested with a fake environment.
 */
public final class ClaudeCodeLocator {

    /** The parts of the environment the search depends on (injected in tests). */
    public record Env(boolean windows, String path, String pathExt, String home, String appData, String localAppData) {
        public static Env current() {
            return new Env(System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows"),
                    System.getenv("PATH"), System.getenv("PATHEXT"), System.getProperty("user.home"),
                    System.getenv("APPDATA"), System.getenv("LOCALAPPDATA"));
        }
    }

    private ClaudeCodeLocator() {
    }

    /** The command prefix that starts the CLI, e.g. {@code [C:\...\claude.exe]} or {@code [cmd.exe, /c, C:\...\claude.cmd]}. */
    public static List<String> command(String configured) {
        return command(configured, Env.current());
    }

    static List<String> command(String configured, Env env) {
        String name = configured == null || configured.isBlank() ? "claude" : configured.strip();
        return find(name, env).map(p -> launch(p, env)).orElse(List.of(name)); // not found: let the OS report it
    }

    /** Where the CLI is, if anywhere. */
    public static Optional<Path> find(String configured) {
        return find(configured == null || configured.isBlank() ? "claude" : configured.strip(), Env.current());
    }

    static Optional<Path> find(String name, Env env) {
        for (Path candidate : candidates(name, env)) {
            if (Files.isRegularFile(candidate) && (env.windows() || Files.isExecutable(candidate))) {
                return Optional.of(candidate.toAbsolutePath());
            }
        }
        return Optional.empty();
    }

    static List<String> launch(Path exe, Env env) {
        String n = exe.getFileName().toString().toLowerCase(Locale.ROOT);
        if (env.windows() && (n.endsWith(".cmd") || n.endsWith(".bat"))) {
            return List.of("cmd.exe", "/c", exe.toString());
        }
        return List.of(exe.toString());
    }

    static List<Path> candidates(String name, Env env) {
        Set<Path> out = new LinkedHashSet<>();
        List<String> names = withExtensions(name, env);
        boolean isPath = name.contains("/") || name.contains("\\");
        if (isPath) {
            names.forEach(n -> out.add(Path.of(n)));
            return new ArrayList<>(out);
        }
        String sep = env.windows() ? ";" : ":";
        if (env.path() != null) {
            for (String dir : env.path().split(sep)) {
                String d = dir.strip().replace("\"", "");
                if (!d.isEmpty()) {
                    names.forEach(n -> out.add(Path.of(d, n)));
                }
            }
        }
        List<Path> known = new ArrayList<>();
        if (env.home() != null) {
            known.add(Path.of(env.home(), ".local", "bin"));            // native installer (all platforms)
            known.add(Path.of(env.home(), ".claude", "local"));         // older "claude migrate-installer" location
            known.add(Path.of(env.home(), ".npm-global", "bin"));
        }
        if (env.appData() != null) {
            known.add(Path.of(env.appData(), "npm"));                   // npm install -g on Windows
        }
        if (env.localAppData() != null) {
            known.add(Path.of(env.localAppData(), "Programs", "claude"));
        }
        if (!env.windows()) {
            known.add(Path.of("/usr/local/bin"));
            known.add(Path.of("/opt/homebrew/bin"));
        }
        for (Path d : known) {
            names.forEach(n -> out.add(d.resolve(n)));
        }
        return new ArrayList<>(out);
    }

    private static List<String> withExtensions(String name, Env env) {
        List<String> names = new ArrayList<>();
        if (!env.windows() || name.contains(".")) {
            names.add(name);
            return names;
        }
        String exts = env.pathExt() == null || env.pathExt().isBlank() ? ".EXE;.CMD;.BAT" : env.pathExt();
        for (String ext : exts.split(";")) {
            String e = ext.strip().toLowerCase(Locale.ROOT);
            if (e.equals(".exe") || e.equals(".cmd") || e.equals(".bat")) {
                names.add(name + e);
            }
        }
        names.add(name);
        return names;
    }
}
