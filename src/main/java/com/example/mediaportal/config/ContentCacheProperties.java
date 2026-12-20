package com.example.mediaportal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.cache")
public record ContentCacheProperties(@DefaultValue("10m") Duration ttl) {
}
