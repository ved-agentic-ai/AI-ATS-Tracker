package com.applicationdesk.adapter.in.web;

import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Who is signed in: {@code local} (single user on this machine) or {@code cognito} (subject of the Cognito token). */
@RestController
@Tag(name = "Session")
public class SessionController {

    public record Me(String id, String authMode) {
    }

    private final CurrentUser user;
    private final AppProperties props;

    public SessionController(CurrentUser user, AppProperties props) {
        this.user = user;
        this.props = props;
    }

    @GetMapping("/api/me")
    @Operation(summary = "The signed-in user's id (used by the browser app as its storage owner)")
    public Me me() {
        return new Me(user.id(), props.security().mode());
    }
}
