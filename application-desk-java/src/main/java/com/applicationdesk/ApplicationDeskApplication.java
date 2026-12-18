package com.applicationdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Application Desk service (Java edition of the browser app, same spec: {@code ApplicationDesk/specs}).
 *
 * <p>Architecture: hexagonal (ports and adapters). {@code domain} holds business rules, {@code application} the use
 * cases and AI/RAG orchestration, {@code adapter} the web API, database and model providers, {@code config} the wiring.
 * See {@code application-desk-java/specs/JAVA_ARCHITECTURE.md}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ApplicationDeskApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApplicationDeskApplication.class, args);
    }
}
