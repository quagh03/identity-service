package com.huylq.identityservice.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.huylq.identityservice.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserDetailsAuthenticationIT {

  @Autowired
  private AuthenticationConfiguration authenticationConfiguration;

  @Autowired
  private UserDetailsService userDetailsService;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Test
  void wiresJpaUserDetailsServiceAndArgon2PasswordEncoder() {
    assertThat(userDetailsService).isInstanceOf(JpaUserDetailsService.class);
    assertThat(passwordEncoder.encode("wiring check passphrase")).startsWith("{argon2}");
  }

  @Test
  void authenticatesActiveSeedUser() throws Exception {
    Authentication authentication = authenticationManager().authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated("alice", localPassphrase("alice")));

    assertThat(authentication.isAuthenticated()).isTrue();
    assertThat(authentication.getName()).isEqualTo("alice");
    assertThat(authentication.getPrincipal()).isInstanceOf(UserAccountPrincipal.class);
    assertThat(((UserAccountPrincipal) authentication.getPrincipal()).getId())
        .isEqualTo(UUID.fromString("11111111-1111-4111-8111-111111111111"));
  }

  @Test
  void rejectsLockedSeedUser() {
    assertThatThrownBy(() -> authenticationManager().authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated("locked", localPassphrase("locked"))))
        .isInstanceOf(LockedException.class);
  }

  @Test
  void rejectsDisabledSeedUser() {
    assertThatThrownBy(() -> authenticationManager().authenticate(
        UsernamePasswordAuthenticationToken.unauthenticated("disabled", localPassphrase("disabled"))))
        .isInstanceOf(DisabledException.class);
  }

  private AuthenticationManager authenticationManager() throws Exception {
    return authenticationConfiguration.getAuthenticationManager();
  }

  private static String localPassphrase(String username) {
    return username + " local passphrase";
  }
}
