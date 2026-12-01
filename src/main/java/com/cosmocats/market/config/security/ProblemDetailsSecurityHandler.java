package com.cosmocats.market.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Security errors happen in filters, before any controller runs. Instead of Spring Security's empty 401/403
 * responses they are handed to the same {@code @RestControllerAdvice} as every other error,
 * so clients always get RFC 9457 problem details.
 */
public class ProblemDetailsSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver exceptionResolver;
    private final String authenticationScheme;

    public ProblemDetailsSecurityHandler(HandlerExceptionResolver exceptionResolver, String authenticationScheme) {
        this.exceptionResolver = exceptionResolver;
        this.authenticationScheme = authenticationScheme;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) {
        // RFC 6750/7235: a 401 has to tell the client which authentication scheme is expected
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, authenticationScheme);
        exceptionResolver.resolveException(request, response, null, authException);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) {
        exceptionResolver.resolveException(request, response, null, accessDeniedException);
    }
}
