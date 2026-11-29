package com.huylq.identityservice.common.response;

import com.huylq.identityservice.common.enums.ErrorCode;

public record ApiError(ErrorCode code, String field, String message) {
  public ApiError(ErrorCode code, String field, String message) {
    this.code = code;
    this.field = field;
    this.message = message;
  }
}
