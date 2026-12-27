package com.huylq.identityservice.identity.service;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.huylq.identityservice.identity.domain.AccountStatus;
import com.huylq.identityservice.identity.domain.Role;
import com.huylq.identityservice.identity.domain.UserAccount;

@Slf4j
public final class UserAccountPrincipal implements UserDetails, Serializable {

  @Serial
  private static final long serialVersionUID = 1L;

  private static final String ROLE_PREFIX = "ROLE_";

  private final UUID id;
  private final String username;
  private final String passwordHash;
  private final List<GrantedAuthority> authorities;
  private final boolean enabled;
  private final boolean accountNonLocked;

  public UserAccountPrincipal(
      UUID id,
      String username,
      String passwordHash,
      Collection<? extends GrantedAuthority> authorities,
      boolean enabled,
      boolean accountNonLocked) {
    this.id = Objects.requireNonNull(id, "id must not be null");
    this.username = Objects.requireNonNull(username, "username must not be null");
    this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash must not be null");
    this.authorities = List.copyOf(Objects.requireNonNull(authorities, "authorities must not be null"));
    this.enabled = enabled;
    this.accountNonLocked = accountNonLocked;
  }

  public static UserAccountPrincipal from(UserAccount account, Instant now) {
    log.debug("Mapping UserAccount to UserAccountPrincipal for username: {}", account.getUsername());
    Objects.requireNonNull(account, "account must not be null");
    Objects.requireNonNull(now, "(Instant)now must not be null");
    return new UserAccountPrincipal(
        account.getId(),
        account.getUsername(),
        account.getPasswordHash(),
        authoritiesFrom(account.getRoles()),
        account.getStatus() != AccountStatus.DISABLED,
        isUnlocked(account, now));
  }

  public UUID getId() {
    return this.id;
  }

  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return this.authorities;
  }

  @Override
  public String getPassword() {
    return this.passwordHash;
  }

  @Override
  public String getUsername() {
    return this.username;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return this.accountNonLocked;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return this.enabled;
  }

  private static boolean isUnlocked(UserAccount account, Instant now) {
    if (account.getStatus() == AccountStatus.LOCKED) {
      return false;
    }
    Instant lockedUntil = account.getLockedUntil();
    return lockedUntil == null || !lockedUntil.isAfter(now);
  }

  private static List<GrantedAuthority> authoritiesFrom(Set<Role> roles) {
    if (roles == null || roles.isEmpty()) {
      return List.of();
    }
    Set<GrantedAuthority> authorities = new LinkedHashSet<>();
    for (Role role : roles) {
      if (role != null && role.getName() != null && !role.getName().isBlank()) {
        authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + role.getName()));
      }
    }
    return List.copyOf(authorities);
  }
}
