package com.applicationdesk.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Two security modes (Strategy, chosen by {@code app.security.mode}):
 *
 * <ul>
 *   <li><b>local</b> (default): one person on their own machine. No sign-in, so {@code mvn spring-boot:run} and the
 *       tests work with no identity provider. The service should only listen on localhost in this mode
 *       (docker-compose binds 127.0.0.1).</li>
 *   <li><b>cognito</b> (AWS): browsers sign in through the Amazon Cognito hosted UI (OIDC authorization-code flow,
 *       HTTP-only session cookie, CSRF token in a readable cookie that {@code service-bridge.js} echoes back); API
 *       clients send a Cognito access token as {@code Bearer} JWT, validated against the pool's published keys.
 *       Unauthenticated {@code /api} calls get 401 (no redirect), pages redirect to the sign-in.</li>
 * </ul>
 * Health probes stay open in both modes so the load balancer and ECS can check the task.
 */
@Configuration
public class SecurityConfig {

    private static final String[] OPEN = {"/actuator/health/**", "/actuator/info", "/error", "/favicon.ico"};

    @Bean
    @ConditionalOnProperty(name = "app.security.mode", havingValue = "local", matchIfMissing = true)
    SecurityFilterChain localChain(HttpSecurity http) throws Exception {
        return commonHeaders(http)
                .csrf(c -> c.disable())   // no cookies or sessions identify anyone in local mode, so there is nothing to forge
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.security.mode", havingValue = "cognito")
    SecurityFilterChain cognitoChain(HttpSecurity http, AppProperties props) throws Exception {
        CsrfTokenRequestAttributeHandler plainToken = new CsrfTokenRequestAttributeHandler(); // SPA reads the raw cookie
        plainToken.setCsrfRequestAttributeName(null); // load the token on every request so the cookie is always set
        return commonHeaders(http)
                .authorizeHttpRequests(a -> a.requestMatchers(OPEN).permitAll().anyRequest().authenticated())
                .oauth2Login(Customizer.withDefaults())                              // browsers: Cognito hosted UI
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))         // API clients: Bearer JWT
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), new AntPathRequestMatcher("/api/**")))
                .csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(plainToken)
                        // A Bearer token is not sent automatically by browsers, so those requests cannot be forged.
                        .ignoringRequestMatchers(r -> r.getHeader("Authorization") != null))
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .logout(l -> l.logoutSuccessUrl(props.security().logoutUrl().isBlank() ? "/" : props.security().logoutUrl()))
                .build();
    }

    private static HttpSecurity commonHeaders(HttpSecurity http) throws Exception {
        return http.headers(h -> h
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .frameOptions(f -> f.sameOrigin()));
    }

    /** Touches the deferred CSRF token so the XSRF-TOKEN cookie is written on the first page load. */
    static final class CsrfCookieFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                throws ServletException, IOException {
            CsrfToken token = (CsrfToken) req.getAttribute(CsrfToken.class.getName());
            if (token != null) {
                token.getToken();
            }
            chain.doFilter(req, res);
        }
    }
}
