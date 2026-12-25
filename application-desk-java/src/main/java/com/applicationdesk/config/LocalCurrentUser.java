package com.applicationdesk.config;

import com.applicationdesk.application.port.out.CurrentUser;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Single-user identity for local runs ({@code app.security.mode=local}, the default). With {@code cognito} the
 * {@link CognitoCurrentUser} is used instead, and every query stays scoped by the signed-in user's subject.
 */
@Component
@ConditionalOnProperty(name = "app.security.mode", havingValue = "local", matchIfMissing = true)
public class LocalCurrentUser implements CurrentUser {
    private final String id;

    public LocalCurrentUser(AppProperties props) {
        this.id = props.security().localUserId();
    }

    @Override
    public String id() {
        return id;
    }
}
