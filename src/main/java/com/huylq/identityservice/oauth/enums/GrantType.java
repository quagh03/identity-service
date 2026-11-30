package com.huylq.identityservice.oauth.enums;

import lombok.Getter;

@Getter
public enum GrantType {
  AUTHORIZATION_CODE("authorization_code"),
  REFRESH_TOKEN("refresh_token"),
  CLIENT_CREDENTIALS("client_credentials"),
  TOKEN_EXCHANGE("urn:ietf:params:oauth:grant-type:token-exchange"),
  DEVICE_CODE("urn:ietf:params:oauth:grant-type:device_code");

  private final String value;

  GrantType(String value) {
    this.value = value;
  }

  public static GrantType fromValue(String value) {
    for (GrantType grantType : values()) {
      if (grantType.value.equals(value)) {
        return grantType;
      }
    }
    throw new IllegalArgumentException("Unknown grant type: " + value);
  }
}
