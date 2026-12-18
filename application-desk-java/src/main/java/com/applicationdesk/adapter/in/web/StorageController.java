package com.applicationdesk.adapter.in.web;

import com.applicationdesk.config.AppProperties;
import com.applicationdesk.config.LocalStorage;
import com.applicationdesk.config.ServiceRestarter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * F-STORE-02: which storage the service is using, and switching it (local mode only). The app shows the answer in its
 * header on every screen, so the user always knows whether their applications are kept permanently.
 */
@RestController
@RequestMapping("/api/storage")
@Tag(name = "Storage")
public class StorageController {

    /**
     * @param active      what this running service writes to: {@code file}, {@code memory} or {@code external}
     * @param selected    the choice for the next start ({@code file} / {@code memory}); null when not switchable
     * @param changeable  false with a configured DATABASE_URL or in the cloud (Cognito) mode
     * @param location    folder of the database file (file mode), or a description of the external database
     * @param restartRequired true when {@code selected} differs from {@code active}
     */
    public record Status(String active, String selected, boolean changeable, String location, boolean restartRequired) {
    }

    public record Change(String mode, boolean restart) {
    }

    private final Environment env;
    private final AppProperties props;
    private final ServiceRestarter restarter;

    public StorageController(Environment env, AppProperties props, ServiceRestarter restarter) {
        this.env = env;
        this.props = props;
        this.restarter = restarter;
    }

    @GetMapping
    @Operation(summary = "Where data is stored now, and the choice for the next start")
    public Status status() {
        String active = LocalStorage.classify(env.getProperty("spring.datasource.url"));
        boolean changeable = changeable(active);
        if (!changeable) {
            return new Status(active, null, false, "external".equals(active) ? describeExternal() : dataDir().toString(), false);
        }
        String selected = LocalStorage.selected(dataDir()).wire();
        return new Status(active, selected, true, dataDir().toString(), !selected.equals(active));
    }

    @PutMapping
    @Operation(summary = "Choose file (permanent) or memory (cleared on restart); optionally restart now to apply it")
    public Status change(@RequestBody Change change) {
        if (!changeable(LocalStorage.classify(env.getProperty("spring.datasource.url")))) {
            throw new IllegalStateException("Storage is set by the server configuration (DATABASE_URL or cloud mode) and cannot be changed here");
        }
        LocalStorage.Mode mode = LocalStorage.Mode.parse(change.mode());
        try {
            LocalStorage.select(dataDir(), mode);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the storage choice in " + dataDir(), e);
        }
        Status s = status();
        if (change.restart() && s.restartRequired()) {
            restarter.restartSoon();
        }
        return s;
    }

    private boolean changeable(String active) {
        return "local".equals(props.security().mode()) && env.getProperty("DATABASE_URL") == null && !"external".equals(active);
    }

    private Path dataDir() {
        String d = env.getProperty("app.storage.data-dir");
        return d == null ? LocalStorage.dataDir(env.getProperty("APP_DATA_DIR")).toAbsolutePath().normalize() : Path.of(d);
    }

    /** Host and database name only: never the user name or password. */
    private String describeExternal() {
        String url = env.getProperty("spring.datasource.url", "");
        int q = url.indexOf('?');
        String bare = q < 0 ? url : url.substring(0, q);
        return bare.startsWith("jdbc:postgresql://") ? "PostgreSQL · " + bare.substring("jdbc:postgresql://".length()) : "Server database";
    }
}
