package com.huylq.identityservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.huylq.identityservice.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PasswordEncoderConfigTest {

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Test
  void encodesNewPasswordsWithArgon2idAndTheConfiguredCost() {
    String encoded = passwordEncoder.encode("alice local passphrase");

    assertThat(encoded).startsWith("{argon2}$argon2id$");
    assertThat(encoded).contains("m=19456,t=2,p=1");
    assertThat(passwordEncoder.matches("alice local passphrase", encoded)).isTrue();
  }

  @Test
  void stillVerifiesLegacyBcryptHashes() {
    String bcryptHash =
        "{bcrypt}" + new BCryptPasswordEncoder().encode("legacy local passphrase");

    assertThat(passwordEncoder.matches("legacy local passphrase", bcryptHash)).isTrue();
  }
}
