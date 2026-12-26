package com.huylq.identityservice.config.properties;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "security.password.argon2")
@Validated
public record Argon2Properties (
  @Min(8) int saltLength,
  @Min(16) int hashLength,
  @Min(1) int parallelism,
  @Min(1) int memory,
  @Min(1) int iterations
) {}
