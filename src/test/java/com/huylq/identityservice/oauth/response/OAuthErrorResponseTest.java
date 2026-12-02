package com.huylq.identityservice.oauth.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.ResponseEntity;

class OAuthErrorResponseTest {

  @ParameterizedTest
  @EnumSource(OAuthErrorCode.class)
  void respondUsesTheStatusDeclaredOnTheCode(OAuthErrorCode code) {
    ResponseEntity<OAuthErrorResponse> response = OAuthErrorResponse.respond(code, "more detail");

    assertThat(response.getStatusCode()).isEqualTo(code.getStatus());
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().error()).isEqualTo(code.getCode());
    assertThat(response.getBody().errorDescription()).isEqualTo("more detail");
  }

  @ParameterizedTest
  @EnumSource(OAuthErrorCode.class)
  void ofAllowsAMissingDescription(OAuthErrorCode code) {
    OAuthErrorResponse response = OAuthErrorResponse.of(code, null);

    assertThat(response.error()).isEqualTo(code.getCode());
    assertThat(response.errorDescription()).isNull();
  }
}
