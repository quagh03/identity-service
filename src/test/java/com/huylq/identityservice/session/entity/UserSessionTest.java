package com.huylq.identityservice.session.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserSessionTest {

  @Test
  void onCreateCopiesCreatedAtWhenLastAccessIsMissing() {
    UserSession session = new UserSession();
    Instant createdAt = Instant.parse("2026-03-01T12:00:00Z");
    session.setCreatedAt(createdAt);

    session.onCreate();

    assertThat(session.getLastAccessedAt()).isEqualTo(createdAt);
  }

  @Test
  void onCreateUsesTheCurrentTimeWhenNoTimestampExists() {
    UserSession session = new UserSession();
    Instant before = Instant.now();

    session.onCreate();

    assertThat(session.getLastAccessedAt()).isAfterOrEqualTo(before);
    assertThat(session.getLastAccessedAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void onCreateKeepsAnExistingLastAccessTime() {
    UserSession session = new UserSession();
    Instant lastAccessedAt = Instant.parse("2026-03-02T09:00:00Z");
    session.setLastAccessedAt(lastAccessedAt);
    session.setCreatedAt(Instant.parse("2026-03-01T12:00:00Z"));

    session.onCreate();

    assertThat(session.getLastAccessedAt()).isEqualTo(lastAccessedAt);
  }

  @Test
  void equalityIsBasedOnIdAndPersistentClass() {
    UUID id = UUID.randomUUID();
    UserSession first = session(id);
    UserSession second = session(id);

    assertThat(first).isEqualTo(second);
    assertThat(first).isNotEqualTo(session(UUID.randomUUID()));
    assertThat(session(null)).isNotEqualTo(session(null));
    assertThat(first).isNotEqualTo(null);
    assertThat(first.hashCode()).isEqualTo(session(null).hashCode());
  }

  private static UserSession session(UUID id) {
    UserSession session = new UserSession();
    session.setId(id);
    return session;
  }
}
