package com.cosmocats.market.config.noauth;

import com.cosmocats.market.config.security.MarketSecurityProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Local development only: no token is needed, every request runs as the user from application-no-auth.properties.
 * Method security still works, because that user has real roles.
 */
@Slf4j
@Configuration
@Profile("no-auth")
public class NoAuthSecurityConfiguration {

    @Bean
    SecurityFilterChain noAuthFilterChain(HttpSecurity http, MarketSecurityProperties properties,
                                          JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        log.warn("Profile 'no-auth' is active: authentication is DISABLED, every request runs as '{}' with roles {}",
                properties.noAuth().subject(), properties.noAuth().roles());
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new NoAuthUserFilter(properties.noAuth(), jwtAuthenticationConverter),
                        AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll());
        return http.build();
    }
}
