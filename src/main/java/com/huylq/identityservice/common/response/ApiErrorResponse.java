package com.huylq.identityservice.common.response;

import java.util.List;

public record ApiErrorResponse(List<ApiError> errors) {

  public ApiErrorResponse {
    errors = errors == null ? List.of() : List.copyOf(errors);
  }

  public static ApiErrorResponse error(List<ApiError> errors) {
    return new ApiErrorResponse(errors);
  }

}
