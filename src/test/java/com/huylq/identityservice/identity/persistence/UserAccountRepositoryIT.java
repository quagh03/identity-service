package com.huylq.identityservice.identity.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.huylq.identityservice.TestcontainersConfiguration;
import com.huylq.identityservice.identity.domain.Role;
import com.huylq.identityservice.identity.domain.UserAccount;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserAccountRepositoryIT {

  @Autowired
  private UserAccountRepository userAccountRepository;

  @Autowired
  private EntityManager entityManager;

  @Test
  @Transactional
  void loadsSeedAliceWithAssignedRoleAfterPersistenceContextClear() {
    UserAccount alice = userAccountRepository.findByUsername("alice").orElseThrow();

    entityManager.clear();

    assertThat(alice.getUsername()).isEqualTo("alice");
    assertThat(alice.getRoles()).extracting(Role::getName).containsExactly("USER");
  }

  @Test
  void returnsEmptyWhenUsernameDoesNotExist() {
    assertThat(userAccountRepository.findByUsername("missing")).isEmpty();
  }
}
