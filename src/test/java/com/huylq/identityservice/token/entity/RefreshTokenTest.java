package com.huylq.identityservice.token.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

  @Test
  void onCreateAssignsIssuedAtWhenItIsMissing() {
    RefreshToken token = new RefreshToken();
    Instant before = Instant.now();

    token.onCreate();

    assertThat(token.getIssuedAt()).isAfterOrEqualTo(before);
    assertThat(token.getIssuedAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void onCreateKeepsAnExistingIssuedAt() {
    RefreshToken token = new RefreshToken();
    Instant issuedAt = Instant.parse("2026-02-01T08:30:00Z");
    token.setIssuedAt(issuedAt);

    token.onCreate();

    assertThat(token.getIssuedAt()).isEqualTo(issuedAt);
  }

  @Test
  void equalityIsBasedOnIdAndPersistentClass() {
    UUID id = UUID.randomUUID();
    RefreshToken first = token(id);
    RefreshToken second = token(id);
    AccessToken otherType = new AccessToken();
    otherType.setId(id);

    assertThat(first).isEqualTo(second);
    assertThat(first).isNotEqualTo(token(UUID.randomUUID()));
    assertThat(token(null)).isNotEqualTo(token(null));
    assertThat(first).isNotEqualTo(otherType);
    assertThat(first.hashCode()).isEqualTo(token(null).hashCode());
  }

  private static RefreshToken token(UUID id) {
    RefreshToken token = new RefreshToken();
    token.setId(id);
    return token;
  }
}
