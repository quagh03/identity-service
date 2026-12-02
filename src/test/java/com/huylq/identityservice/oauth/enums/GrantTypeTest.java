package com.huylq.identityservice.oauth.enums;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GrantTypeTest {

  @ParameterizedTest
  @EnumSource(GrantType.class)
  void fromValueResolvesEveryDeclaredGrant(GrantType grantType) {
    assertThat(GrantType.fromValue(grantType.getValue())).isSameAs(grantType);
  }

  @Test
  void fromValueRejectsAnUnknownGrant() {
    assertThatThrownBy(() -> GrantType.fromValue("password"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unknown grant type: password");
  }

  @Test
  void fromValueRejectsADifferentCase() {
    assertThatThrownBy(() -> GrantType.fromValue("AUTHORIZATION_CODE"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unknown grant type: AUTHORIZATION_CODE");
  }
}
