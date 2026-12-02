package com.huylq.identityservice.oauth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class OAuthConsentTest {

  @Test
  void onCreateAssignsGrantedAtWhenItIsMissing() {
    OAuthConsent consent = new OAuthConsent();
    Instant before = Instant.now();

    consent.onCreate();

    assertThat(consent.getGrantedAt()).isAfterOrEqualTo(before);
    assertThat(consent.getGrantedAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void onCreateKeepsAnExistingGrantedAt() {
    OAuthConsent consent = new OAuthConsent();
    Instant grantedAt = Instant.parse("2026-04-01T00:00:00Z");
    consent.setGrantedAt(grantedAt);

    consent.onCreate();

    assertThat(consent.getGrantedAt()).isEqualTo(grantedAt);
  }
}
