package com.huylq.identityservice.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.huylq.identityservice.identity.domain.AccountStatus;
import com.huylq.identityservice.identity.domain.Role;
import com.huylq.identityservice.identity.domain.UserAccount;
import com.huylq.identityservice.identity.persistence.UserAccountRepository;

@ExtendWith(MockitoExtension.class)
class JpaUserDetailsServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final UUID ALICE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
  private static final UUID USER_ROLE_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
  private static final UUID ADMIN_ROLE_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
  private static final String PASSWORD_HASH = "{argon2}unit-test-hash";

  @Mock
  private UserAccountRepository userAccountRepository;

  private JpaUserDetailsService userDetailsService;

  @BeforeEach
  void setUp() {
    userDetailsService = new JpaUserDetailsService(
        userAccountRepository,
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void loadsActiveUserAsEnabledUnlockedWithSeededRole() {
    stubUser(account("alice", ALICE_ID, AccountStatus.ACTIVE, null, role(USER_ROLE_ID, "USER")));

    UserAccountPrincipal principal = load("alice");

    assertThat(principal.isEnabled()).isTrue();
    assertThat(principal.isAccountNonLocked()).isTrue();
    assertThat(principal.isAccountNonExpired()).isTrue();
    assertThat(principal.isCredentialsNonExpired()).isTrue();
    assertThat(authorityNames(principal)).containsExactly("ROLE_USER");
  }

  @Test
  void mapsLockedUserAsAccountLocked() {
    stubUser(account("locked", UUID.randomUUID(), AccountStatus.LOCKED, null, role(USER_ROLE_ID, "USER")));

    UserAccountPrincipal principal = load("locked");

    assertThat(principal.isAccountNonLocked()).isFalse();
    assertThat(principal.isEnabled()).isTrue();
  }

  @Test
  void mapsDisabledUserAsDisabled() {
    stubUser(account("disabled", UUID.randomUUID(), AccountStatus.DISABLED, null, role(USER_ROLE_ID, "USER")));

    UserAccountPrincipal principal = load("disabled");

    assertThat(principal.isEnabled()).isFalse();
  }

  @Test
  void mapsFutureLockedUntilAsAccountLocked() {
    stubUser(account(
        "alice",
        ALICE_ID,
        AccountStatus.ACTIVE,
        NOW.plusSeconds(60),
        role(USER_ROLE_ID, "USER")));

    assertThat(load("alice").isAccountNonLocked()).isFalse();
  }

  @Test
  void mapsPastLockedUntilAsUnlocked() {
    stubUser(account(
        "alice",
        ALICE_ID,
        AccountStatus.ACTIVE,
        NOW.minusSeconds(60),
        role(USER_ROLE_ID, "USER")));

    assertThat(load("alice").isAccountNonLocked()).isTrue();
  }

  @Test
  void mapsLockedUntilEqualToNowAsUnlocked() {
    stubUser(account("alice", ALICE_ID, AccountStatus.ACTIVE, NOW, role(USER_ROLE_ID, "USER")));

    assertThat(load("alice").isAccountNonLocked()).isTrue();
  }

  @Test
  void keepsManualLockedStatusEvenWhenLockedUntilIsPast() {
    stubUser(account(
        "locked",
        UUID.randomUUID(),
        AccountStatus.LOCKED,
        NOW.minusSeconds(60),
        role(USER_ROLE_ID, "USER")));

    assertThat(load("locked").isAccountNonLocked()).isFalse();
  }

  @Test
  void preservesUsernameAndUserId() {
    stubUser(account("alice", ALICE_ID, AccountStatus.ACTIVE, null, role(USER_ROLE_ID, "USER")));

    UserAccountPrincipal principal = load("alice");

    assertThat(principal.getUsername()).isEqualTo("alice");
    assertThat(principal.getUsername()).isNotEqualTo(ALICE_ID.toString());
    assertThat(principal.getId()).isEqualTo(ALICE_ID);
    assertThat(principal.getPassword()).isEqualTo(PASSWORD_HASH);
  }

  @Test
  void mapsAdminRoleWithoutPermissionAuthorities() {
    stubUser(account("admin", UUID.randomUUID(), AccountStatus.ACTIVE, null, role(ADMIN_ROLE_ID, "ADMIN")));

    assertThat(authorityNames(load("admin"))).containsExactly("ROLE_ADMIN");
  }

  @Test
  void collapsesDuplicateRoleAuthorities() {
    Role first = role(USER_ROLE_ID, "USER");
    Role second = role(UUID.randomUUID(), "USER");
    stubUser(account("alice", ALICE_ID, AccountStatus.ACTIVE, null, first, second));

    assertThat(authorityNames(load("alice"))).containsExactly("ROLE_USER");
  }

  @Test
  void returnsEmptyAuthoritiesWhenUserHasNoRoles() {
    stubUser(account("alice", ALICE_ID, AccountStatus.ACTIVE, null));

    assertThat(load("alice").getAuthorities()).isEmpty();
  }

  @Test
  void throwsUsernameNotFoundExceptionForUnknownUsername() {
    when(userAccountRepository.findByUsername("missing")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing"))
        .isInstanceOf(UsernameNotFoundException.class)
        .hasMessageNotContaining(PASSWORD_HASH)
        .hasMessageNotContaining("password");
  }

  private UserAccountPrincipal load(String username) {
    return (UserAccountPrincipal) userDetailsService.loadUserByUsername(username);
  }

  private void stubUser(UserAccount account) {
    when(userAccountRepository.findByUsername(account.getUsername())).thenReturn(Optional.of(account));
  }

  private static UserAccount account(
      String username,
      UUID id,
      AccountStatus status,
      Instant lockedUntil,
      Role... roles) {
    UserAccount account = new UserAccount();
    account.setId(id);
    account.setUsername(username);
    account.setEmail(username + "@example.test");
    account.setPasswordHash(PASSWORD_HASH);
    account.setStatus(status);
    account.setFailedLogins(0);
    account.setLockedUntil(lockedUntil);
    account.setCreatedAt(NOW);
    account.setUpdatedAt(NOW);
    account.setRoles(new HashSet<>(Set.of(roles)));
    return account;
  }

  private static Role role(UUID id, String name) {
    Role role = new Role();
    role.setId(id);
    role.setName(name);
    role.setDescription(name);
    role.setPermissions(new HashSet<>());
    return role;
  }

  private static java.util.List<String> authorityNames(UserAccountPrincipal principal) {
    return principal.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
  }
}
