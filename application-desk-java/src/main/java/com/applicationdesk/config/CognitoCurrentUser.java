package com.applicationdesk.config;

import com.applicationdesk.application.port.out.CurrentUser;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * The signed-in Amazon Cognito user ({@code app.security.mode=cognito}). The id is the token's {@code sub}: stable,
 * unique per user pool, and not personal data such as an e-mail address, so it is a safe owner key in the database.
 *
 * <p>Two ways in, one id: browsers sign in through the Cognito hosted UI (OIDC login, session cookie, principal is an
 * {@link OidcUser}); API clients send {@code Authorization: Bearer <access token>} (principal is a JWT). Both carry
 * the same {@code sub}, so a user sees the same data either way.
 */
@Component
@ConditionalOnProperty(name = "app.security.mode", havingValue = "cognito")
public class CognitoCurrentUser implements CurrentUser {

    @Override
    public String id() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a instanceof JwtAuthenticationToken jwt) {
            return jwt.getToken().getSubject();
        }
        if (a != null && a.getPrincipal() instanceof OidcUser oidc) {
            return oidc.getSubject();
        }
        // The security filter chain rejects unauthenticated /api calls before they get here.
        throw new IllegalStateException("No signed-in user");
    }
}
