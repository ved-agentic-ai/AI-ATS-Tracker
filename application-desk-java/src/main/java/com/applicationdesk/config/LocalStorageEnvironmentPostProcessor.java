package com.applicationdesk.config;

import java.nio.file.Path;
import java.util.Map;
import org.apache.commons.logging.Log;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Runs before the database is set up and supplies {@code APPDESK_LOCAL_DB_URL}, which {@code application.yml} uses
 * when no {@code DATABASE_URL} is given: the H2 file in the data directory (default) or H2 in memory, as chosen in
 * Settings. If the data directory cannot be written (for example a read-only container), it falls back to memory
 * and says so in the log.
 *
 * <p>Tests pin {@code APPDESK_LOCAL_DB_URL} to an in-memory database (Surefire system property), which takes
 * precedence over this low-priority source, so test runs never touch the user's data.
 */
public class LocalStorageEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String URL_PROPERTY = "APPDESK_LOCAL_DB_URL";
    private final Log log;

    public LocalStorageEnvironmentPostProcessor(DeferredLogFactory logs) {
        this.log = logs.getLog(LocalStorageEnvironmentPostProcessor.class);
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        Path dir = LocalStorage.dataDir(env.getProperty("APP_DATA_DIR"));
        LocalStorage.Mode mode = LocalStorage.selected(dir);
        if (mode == LocalStorage.Mode.FILE && !LocalStorage.writable(dir)) {
            log.warn("Data directory " + dir + " is not writable; using a temporary in-memory database instead");
            mode = LocalStorage.Mode.MEMORY;
        }
        String url = LocalStorage.jdbcUrl(mode, dir);
        env.getPropertySources().addLast(new MapPropertySource("appdesk-local-storage", Map.of(
                URL_PROPERTY, url,
                "app.storage.data-dir", dir.toAbsolutePath().normalize().toString())));
        if (env.getProperty("DATABASE_URL") == null) {
            log.info("Local storage: " + (mode == LocalStorage.Mode.FILE ? "permanent file in " + dir.toAbsolutePath().normalize()
                    : "temporary (in memory, cleared on restart)"));
        }
    }
}
