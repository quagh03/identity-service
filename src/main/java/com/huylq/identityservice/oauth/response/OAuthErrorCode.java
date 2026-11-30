package com.huylq.identityservice.oauth.response;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum OAuthErrorCode {

  INVALID_REQUEST("invalid_request", HttpStatus.BAD_REQUEST),
  INVALID_CLIENT("invalid_client", HttpStatus.UNAUTHORIZED),
  INVALID_GRANT("invalid_grant", HttpStatus.BAD_REQUEST),
  UNAUTHORIZED_CLIENT("unauthorized_client", HttpStatus.BAD_REQUEST),
  UNSUPPORTED_GRANT_TYPE("unsupported_grant_type", HttpStatus.BAD_REQUEST),
  UNSUPPORTED_RESPONSE_TYPE("unsupported_response_type", HttpStatus.BAD_REQUEST),
  INVALID_SCOPE("invalid_scope", HttpStatus.BAD_REQUEST),
  ACCESS_DENIED("access_denied", HttpStatus.FORBIDDEN),
  INVALID_TOKEN("invalid_token", HttpStatus.UNAUTHORIZED),
  INVALID_TARGET("invalid_target", HttpStatus.BAD_REQUEST);

  private final String code;
  private final HttpStatus status;

  OAuthErrorCode(String code, HttpStatus status) {
    this.code = code;
    this.status = status;
  }

}
