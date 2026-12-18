package com.applicationdesk.config;

import com.applicationdesk.adapter.out.llm.ModelConnectionService;
import com.applicationdesk.adapter.out.llm.RoutingLanguageModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

/** Model wiring: one routing model for the whole application, connected once the application is ready. */
@Configuration
public class AiConfig {

    @Bean
    RoutingLanguageModel languageModel() {
        return new RoutingLanguageModel();
    }

    @Bean
    ModelConnectionService modelConnectionService(RoutingLanguageModel router, AppProperties props, ObjectMapper mapper) {
        return new ModelConnectionService(router, props, mapper);
    }

    @Bean
    StartupConnector startupConnector(ModelConnectionService connections) {
        return new StartupConnector(connections);
    }

    /** Connects after start-up so a slow CLI check never delays the health endpoint. */
    public static class StartupConnector {
        private final ModelConnectionService connections;

        StartupConnector(ModelConnectionService connections) {
            this.connections = connections;
        }

        @EventListener(ApplicationReadyEvent.class)
        public void connect() {
            connections.connectOnStartup();
        }
    }
}
