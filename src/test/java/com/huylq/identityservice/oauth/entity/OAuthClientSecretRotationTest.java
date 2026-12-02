package com.huylq.identityservice.oauth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class OAuthClientSecretRotationTest {

  @Test
  void onCreateAssignsRotatedAtWhenItIsMissing() {
    OAuthClientSecretRotation rotation = new OAuthClientSecretRotation();
    Instant before = Instant.now();

    rotation.onCreate();

    assertThat(rotation.getRotatedAt()).isAfterOrEqualTo(before);
    assertThat(rotation.getRotatedAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void onCreateKeepsAnExistingRotatedAt() {
    OAuthClientSecretRotation rotation = new OAuthClientSecretRotation();
    Instant rotatedAt = Instant.parse("2026-04-02T00:00:00Z");
    rotation.setRotatedAt(rotatedAt);

    rotation.onCreate();

    assertThat(rotation.getRotatedAt()).isEqualTo(rotatedAt);
  }
}
