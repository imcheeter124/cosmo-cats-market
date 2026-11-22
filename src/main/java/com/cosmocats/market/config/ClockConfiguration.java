package com.cosmocats.market.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfiguration {

    // A Clock bean instead of Instant.now() lets tests control "now"
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
