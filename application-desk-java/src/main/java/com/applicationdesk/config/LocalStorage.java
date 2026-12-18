package com.applicationdesk.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Where the service keeps its data when no database is configured (laptop use). Two choices, picked in the app's
 * Settings and remembered in {@code <data dir>/storage.properties}:
 *
 * <ul>
 *   <li>{@link Mode#FILE} (default): an H2 database file in the data directory. Survives restarts.</li>
 *   <li>{@link Mode#MEMORY}: H2 in memory. Everything is gone when the service stops (demos, trying things out).</li>
 * </ul>
 * A configured {@code DATABASE_URL} (PostgreSQL, Amazon RDS) always wins and cannot be switched from the UI.
 *
 * <p>The data directory defaults to {@code ~/.application-desk} rather than the project folder, so a synced folder
 * (OneDrive, Dropbox) never syncs a database file while it is being written, and {@code git clean} cannot delete it.
 * Plain Java with no Spring types, so it is unit-tested without a container.
 */
public final class LocalStorage {

    public enum Mode {
        FILE, MEMORY;

        public String wire() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Mode parse(String s) {
            if (s == null) {
                throw new IllegalArgumentException("Storage mode is required (file or memory)");
            }
            return switch (s.strip().toLowerCase(Locale.ROOT)) {
                case "file" -> FILE;
                case "memory" -> MEMORY;
                default -> throw new IllegalArgumentException("Storage mode must be file or memory, not " + s);
            };
        }
    }

    /** H2 settings shared by both modes: PostgreSQL compatibility, so the same Flyway scripts run everywhere. */
    static final String H2_OPTIONS = ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH";
    static final String SETTINGS_FILE = "storage.properties";

    private LocalStorage() {
    }

    /** {@code APP_DATA_DIR} or {@code ~/.application-desk}. */
    public static Path dataDir(String configured) {
        return configured == null || configured.isBlank()
                ? Path.of(System.getProperty("user.home"), ".application-desk")
                : Path.of(configured);
    }

    /** JDBC URL for a mode. Forward slashes work on Windows too; AUTO_SERVER lets a DB tool open the file meanwhile. */
    public static String jdbcUrl(Mode mode, Path dir) {
        if (mode == Mode.MEMORY) {
            return "jdbc:h2:mem:appdesk" + H2_OPTIONS + ";DB_CLOSE_DELAY=-1";
        }
        String file = dir.toAbsolutePath().normalize().resolve("appdesk").toString().replace('\\', '/');
        return "jdbc:h2:file:" + file + H2_OPTIONS + ";AUTO_SERVER=TRUE";
    }

    /** What a JDBC URL stores into: {@code file}, {@code memory} or {@code external} (PostgreSQL / anything else). */
    public static String classify(String jdbcUrl) {
        if (jdbcUrl == null) {
            return "external";
        }
        if (jdbcUrl.startsWith("jdbc:h2:mem:")) {
            return "memory";
        }
        if (jdbcUrl.startsWith("jdbc:h2:file:") || jdbcUrl.startsWith("jdbc:h2:./") || jdbcUrl.startsWith("jdbc:h2:~")) {
            return "file";
        }
        return "external";
    }

    /** The remembered choice; {@link Mode#FILE} when nothing was chosen yet or the file is unreadable. */
    public static Mode selected(Path dir) {
        Path f = dir.resolve(SETTINGS_FILE);
        if (!Files.isRegularFile(f)) {
            return Mode.FILE;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
            return Mode.parse(p.getProperty("mode", "file"));
        } catch (IOException | IllegalArgumentException e) {
            return Mode.FILE;
        }
    }

    /** Remember a choice (applies at the next start). */
    public static void select(Path dir, Mode mode) throws IOException {
        Files.createDirectories(dir);
        Properties p = new Properties();
        p.setProperty("mode", mode.wire());
        try (OutputStream out = Files.newOutputStream(dir.resolve(SETTINGS_FILE))) {
            p.store(out, "Application Desk storage: file (permanent) or memory (cleared on restart)");
        }
    }

    /** True when the directory exists or can be created and written. */
    public static boolean writable(Path dir) {
        try {
            Files.createDirectories(dir);
            return Files.isWritable(dir);
        } catch (IOException | SecurityException e) {
            return false;
        }
    }
}
