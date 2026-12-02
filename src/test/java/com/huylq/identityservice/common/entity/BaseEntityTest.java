package com.huylq.identityservice.common.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.huylq.identityservice.authorization.entity.Role;
import com.huylq.identityservice.user.entity.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BaseEntityTest {

  @Test
  void entitiesWithTheSameIdAreEqual() {
    UUID id = UUID.randomUUID();
    User first = user(id);
    User second = user(id);

    assertThat(first).isEqualTo(second);
    assertThat(first.hashCode()).isEqualTo(second.hashCode());
  }

  @Test
  void aTransientEntityIsOnlyEqualToItself() {
    User first = user(null);
    User second = user(null);

    assertThat(first).isEqualTo(first);
    assertThat(first).isNotEqualTo(second);
    assertThat(first).isNotEqualTo(null);
  }

  @Test
  void differentIdsAreNotEqual() {
    User first = user(UUID.randomUUID());
    User second = user(UUID.randomUUID());

    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void equalityUsesThePersistentClass() {
    UUID id = UUID.randomUUID();
    User user = user(id);
    Role role = new Role();
    role.setId(id);

    assertThat(user).isNotEqualTo(role);
    assertThat(user.hashCode()).isNotEqualTo(role.hashCode());
  }

  @Test
  void hashCodeDependsOnTheClassRatherThanTheId() {
    User first = user(UUID.randomUUID());
    User second = user(null);

    assertThat(first.hashCode()).isEqualTo(second.hashCode());
  }

  private static User user(UUID id) {
    User user = new User();
    user.setId(id);
    return user;
  }
}
