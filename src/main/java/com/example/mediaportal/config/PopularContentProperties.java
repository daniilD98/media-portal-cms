package com.example.mediaportal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.popular")
public record PopularContentProperties(
        @DefaultValue("60m") Duration window,
        @DefaultValue("10") int limit
) {
}
