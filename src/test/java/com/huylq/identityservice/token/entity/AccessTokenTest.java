package com.huylq.identityservice.token.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccessTokenTest {

  @Test
  void onCreateAssignsIssuedAtWhenItIsMissing() {
    AccessToken token = new AccessToken();
    Instant before = Instant.now();

    token.onCreate();

    assertThat(token.getIssuedAt()).isNotNull();
    assertThat(token.getIssuedAt()).isAfterOrEqualTo(before);
    assertThat(token.getIssuedAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void onCreateKeepsAnExistingIssuedAt() {
    AccessToken token = new AccessToken();
    Instant issuedAt = Instant.parse("2026-01-15T10:00:00Z");
    token.setIssuedAt(issuedAt);

    token.onCreate();

    assertThat(token.getIssuedAt()).isEqualTo(issuedAt);
  }

  @Test
  void equalityIsBasedOnIdAndPersistentClass() {
    UUID id = UUID.randomUUID();
    AccessToken first = token(id);
    AccessToken second = token(id);
    AccessToken unsaved = token(null);
    RefreshToken otherType = new RefreshToken();
    otherType.setId(id);

    assertThat(first).isEqualTo(second);
    assertThat(first.hashCode()).isEqualTo(second.hashCode());
    assertThat(first).isNotEqualTo(token(UUID.randomUUID()));
    assertThat(unsaved).isNotEqualTo(token(null));
    assertThat(unsaved).isEqualTo(unsaved);
    assertThat(first).isNotEqualTo(otherType);
    assertThat(first).isNotEqualTo(null);
  }

  @Test
  void hashCodeDoesNotChangeWhenTheIdIsAssigned() {
    AccessToken token = token(null);
    int before = token.hashCode();
    token.setId(UUID.randomUUID());

    assertThat(token.hashCode()).isEqualTo(before);
  }

  private static AccessToken token(UUID id) {
    AccessToken token = new AccessToken();
    token.setId(id);
    return token;
  }
}
