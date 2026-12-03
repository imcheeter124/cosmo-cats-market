package com.cosmocats.market.config.noauth;

import com.cosmocats.market.config.security.MarketSecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Puts a fake JWT with the configured user into the security context, as if a real token had been validated.
 * The same converter as in production turns its roles into authorities.
 */
class NoAuthUserFilter extends OncePerRequestFilter {

    private final Jwt localUser;
    private final JwtAuthenticationConverter converter;

    NoAuthUserFilter(MarketSecurityProperties.NoAuth user, JwtAuthenticationConverter converter) {
        this.converter = converter;
        this.localUser = Jwt.withTokenValue("no-auth")
                .header("alg", "none")
                .subject(user.subject())
                .claim("roles", user.roles())
                .issuedAt(Instant.EPOCH)
                .expiresAt(Instant.MAX)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(converter.convert(localUser));
        SecurityContextHolder.setContext(context);
        chain.doFilter(request, response);
    }
}
