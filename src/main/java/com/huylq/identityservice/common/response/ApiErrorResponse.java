package com.huylq.identityservice.common.response;

import com.huylq.identityservice.correlation.CorrelationContext;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
    List<ApiError> errors,
    String correlationId,
    Instant timestamp
) {

  public static ApiErrorResponse error(List<ApiError> errors) {
    return new ApiErrorResponse(
        errors == null ? List.of() : List.copyOf(errors),
        CorrelationContext.current(),
        Instant.now()
    );
  }

}


