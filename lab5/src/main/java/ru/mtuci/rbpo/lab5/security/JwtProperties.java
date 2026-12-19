package ru.mtuci.rbpo.lab5.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
    String secret,
    Duration accessTtl,
    Duration refreshTtl
) {}
