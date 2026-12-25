package com.applicationdesk.support;

import com.applicationdesk.application.ai.OutputContractValidator;
import com.applicationdesk.application.prompt.PromptRegistry;
import com.applicationdesk.application.prompt.PromptTemplate;
import com.applicationdesk.application.prompt.PromptTemplateParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads the shared prompts, AI schemas and golden files from the test classpath without Spring, so domain and
 * application tests stay plain, fast JUnit tests (no application context).
 */
public final class TestResources {
    private TestResources() {
    }

    public static final ObjectMapper MAPPER = new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public static PromptRegistry prompts() {
        PromptTemplateParser parser = new PromptTemplateParser();
        List<PromptTemplate> all = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir("prompts/rules.truth.md"))) {
            files.filter(p -> p.toString().endsWith(".md")).sorted()
                    .forEach(p -> all.add(parser.parse(p.getFileName().toString(), read(p))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new PromptRegistry(all);
    }

    public static OutputContractValidator contracts() {
        Map<String, JsonNode> m = new HashMap<>();
        try (Stream<Path> files = Files.list(dir("schemas/ai/cv.schema.json"))) {
            files.filter(p -> p.toString().endsWith(".schema.json")).forEach(p -> {
                JsonNode n = json(read(p));
                m.put(n.get("$id").asText(), n);
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new OutputContractValidator(m);
    }

    public static String text(String classpathResource) {
        try (InputStream in = TestResources.class.getClassLoader().getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IllegalStateException("Missing test resource " + classpathResource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static JsonNode json(String raw) {
        try {
            return MAPPER.readTree(raw);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path dir(String anyFile) {
        try {
            var url = TestResources.class.getClassLoader().getResource(anyFile);
            if (url == null) {
                throw new IllegalStateException("Missing " + anyFile + " on the test classpath (run through Maven)");
            }
            return Path.of(url.toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String read(Path p) {
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
