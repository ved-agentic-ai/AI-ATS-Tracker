package com.applicationdesk.adapter.in.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves the full Application Desk browser app at {@code /}: the same single {@code index.html} that runs as a
 * Claude artifact or on Vercel (Maven copies {@code ../ApplicationDesk/index.html} to {@code classpath:webapp/index.html}).
 *
 * <p>One tag is added on the way out, {@code <meta name="appdesk-server">}. It switches on {@code service-bridge.js}
 * inside the app, which then saves to this service's database and calls models through this service. The page is
 * otherwise byte-for-byte the tested build, so there is one UI to maintain, not two. The developer console moved to
 * {@code /console.html}.
 */
@RestController
public class WebAppController {

    static final String MARKER = "<meta name=\"appdesk-server\" content=\"1\">";
    private final String page;

    public WebAppController() {
        this.page = load();
    }

    @GetMapping(path = {"/", "/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> app() {
        if (page == null) { // built without the browser app (should not happen with Maven): show the console instead
            return ResponseEntity.status(302).header(HttpHeaders.LOCATION, "/console.html").build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())                 // always revalidate: a deploy changes the app
                .header("X-Content-Type-Options", "nosniff")
                .header("Referrer-Policy", "no-referrer")
                .body(page);
    }

    /** Adds the marker right after {@code <head>}; package-private for the unit test. */
    static String inject(String html) {
        int i = html.toLowerCase(Locale.ROOT).indexOf("<head>");
        return i < 0 ? MARKER + html : html.substring(0, i + 6) + MARKER + html.substring(i + 6);
    }

    private static String load() {
        ClassPathResource r = new ClassPathResource("webapp/index.html");
        if (!r.exists()) {
            return null;
        }
        try (InputStream in = r.getInputStream()) {
            return inject(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the browser app", e);
        }
    }
}
