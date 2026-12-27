package com.huylq.identityservice.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.huylq.identityservice.TestcontainersConfiguration;

@SpringBootTest
@Import({TestcontainersConfiguration.class, JpaUserDetailsServiceIT.FixedClockConfiguration.class})
class JpaUserDetailsServiceIT {

  private static final Instant FROZEN = Instant.parse("2026-01-01T00:00:00Z");
  private static final UUID ALICE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
  private static final UUID ADMIN_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");

  @Autowired
  private JpaUserDetailsService userDetailsService;

  @Autowired
  private UserDetailsService springUserDetailsService;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @AfterEach
  void restoreAliceLock() {
    jdbcTemplate.update("UPDATE users SET locked_until = NULL WHERE username = 'alice'");
  }

  @Test
  void loadsSeedAliceAsEnabledUnlockedUser() {
    UserAccountPrincipal principal = load("alice");

    assertThat(springUserDetailsService).isSameAs(userDetailsService);
    assertThat(principal.getId()).isEqualTo(ALICE_ID);
    assertThat(principal.getUsername()).isEqualTo("alice");
    assertThat(principal.isEnabled()).isTrue();
    assertThat(principal.isAccountNonLocked()).isTrue();
    assertThat(authorityNames(principal)).containsExactly("ROLE_USER");
    assertThat(principal.getPassword()).startsWith("{argon2}");
  }

  @Test
  void loadsSeedAdminWithAdminRole() {
    UserAccountPrincipal principal = load("admin");

    assertThat(principal.getId()).isEqualTo(ADMIN_ID);
    assertThat(authorityNames(principal)).containsExactly("ROLE_ADMIN");
  }

  @Test
  void loadsSeedLockedUserAsAccountLocked() {
    UserAccountPrincipal principal = load("locked");

    assertThat(principal.isAccountNonLocked()).isFalse();
    assertThat(principal.isEnabled()).isTrue();
  }

  @Test
  void loadsSeedDisabledUserAsDisabled() {
    assertThat(load("disabled").isEnabled()).isFalse();
  }

  @Test
  void mapsPersistedFutureLockedUntilAsAccountLocked() {
    jdbcTemplate.update(
        "UPDATE users SET locked_until = ? WHERE username = 'alice'",
        Timestamp.from(FROZEN.plusSeconds(900)));

    assertThat(load("alice").isAccountNonLocked()).isFalse();
  }

  @Test
  void throwsUsernameNotFoundExceptionForUnknownSeedUsername() {
    assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing"))
        .isInstanceOf(UsernameNotFoundException.class);
  }

  private UserAccountPrincipal load(String username) {
    return (UserAccountPrincipal) userDetailsService.loadUserByUsername(username);
  }

  private static java.util.List<String> authorityNames(UserAccountPrincipal principal) {
    return principal.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class FixedClockConfiguration {

    @Bean
    @Primary
    Clock fixedClock() {
      return Clock.fixed(FROZEN, ZoneOffset.UTC);
    }
  }
}
