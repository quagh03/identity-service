package com.huylq.identityservice.config;

import java.util.HashMap;
import java.util.Map;

import com.huylq.identityservice.config.properties.Argon2Properties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class PasswordEncoderConfig {

  private final Argon2Properties argon2Properties;

  @Bean
  public PasswordEncoder passwordEncoder() {
    Map<String, PasswordEncoder> encoders = new HashMap<>();
    encoders.put(
        "argon2",
        new Argon2PasswordEncoder(
            argon2Properties.saltLength(),
            argon2Properties.hashLength(),
            argon2Properties.parallelism(),
            argon2Properties.memory(),
            argon2Properties.iterations()));
    encoders.put("bcrypt", new BCryptPasswordEncoder());
    return new DelegatingPasswordEncoder("argon2", encoders);
  }
}
