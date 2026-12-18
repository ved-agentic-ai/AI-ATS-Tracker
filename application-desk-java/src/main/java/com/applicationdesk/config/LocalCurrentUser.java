package com.applicationdesk.config;

import com.applicationdesk.application.port.out.CurrentUser;
import org.springframework.stereotype.Component;

/**
 * Single-user identity for local runs. On AWS this bean is replaced by one that reads the subject of the
 * Amazon Cognito JWT (Spring Security resource server, Phase 3), and every query stays scoped by it.
 */
@Component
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
