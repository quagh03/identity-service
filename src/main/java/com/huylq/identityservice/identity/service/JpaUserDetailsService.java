package com.huylq.identityservice.identity.service;

import com.huylq.identityservice.identity.domain.UserAccount;
import com.huylq.identityservice.identity.persistence.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
@NullMarked
public class JpaUserDetailsService implements UserDetailsService {

  private final UserAccountRepository userAccountRepository;
  private final Clock clock;

  @Override
  @Transactional(readOnly = true)
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    log.debug("Started to load spring security UserDetails for username: {}", username);

    UserAccount userAccount = userAccountRepository.findByUsername(username)
        .orElseThrow(() -> new UsernameNotFoundException(
            "User not found with username: " + username
        ));

    return UserAccountPrincipal.from(userAccount, Instant.now(clock));
  }
}
