package com.huylq.identityservice.common.enums;

import lombok.Getter;

@Getter
public enum ErrorCode {

  // Common errors
  INTERNAL_SERVER_ERROR("Internal server error"),
  INVALID_REQUEST("Invalid request"),
  VALIDATION_FAILED("Validation failed"),
  RESOURCE_NOT_FOUND("Resource not found"),

  // Authentication errors
  INVALID_CREDENTIALS("Invalid credentials"),
  UNAUTHORIZED("Unauthorized"),
  ACCESS_DENIED("Access denied"),
  TOKEN_EXPIRED("Token expired"),
  INVALID_TOKEN("Invalid token");

  private final String message;

  ErrorCode(String message) {
    this.message = message;
  }

}