package com.cosmocats.market.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates service-to-service calls by the {@code X-API-KEY} header.
 * Without the header the request stays anonymous and the authorization rules answer 401;
 * a wrong key is rejected right here.
 */
@Slf4j
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-KEY";
    static final String CLIENT_NAME = "reporting-service";
    static final String ROLE = "ROLE_REPORTING";

    private final List<String> acceptedKeyHashes;
    private final AuthenticationEntryPoint entryPoint;

    public ApiKeyAuthenticationFilter(List<String> acceptedKeyHashes, AuthenticationEntryPoint entryPoint) {
        this.acceptedKeyHashes = acceptedKeyHashes;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String apiKey = request.getHeader(HEADER);
        if (apiKey == null) {
            chain.doFilter(request, response);
            return;
        }

        if (!isAccepted(apiKey)) {
            log.warn("Rejected request to {} with an invalid API key", request.getRequestURI());
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new BadCredentialsException("Invalid API key"));
            return;
        }

        PreAuthenticatedAuthenticationToken authentication = new PreAuthenticatedAuthenticationToken(
                CLIENT_NAME, null, List.of(new SimpleGrantedAuthority(ROLE)));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        chain.doFilter(request, response);
    }

    private boolean isAccepted(String apiKey) {
        boolean accepted = false;
        // No early exit: every configured hash is checked, so timing does not depend on which key matched
        for (String hash : acceptedKeyHashes) {
            accepted |= ApiKeyHasher.matches(apiKey, hash);
        }
        return accepted;
    }
}
