package com.huylq.identityservice.common.response;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huylq.identityservice.common.enums.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApiErrorResponseTest {

  @Test
  void nullErrorsBecomeAnEmptyList() {
    ApiErrorResponse response = new ApiErrorResponse(null);

    assertThat(response.errors()).isEmpty();
  }

  @Test
  void errorFactoryCopiesTheList() {
    ApiError error = new ApiError(ErrorCode.INVALID_REQUEST, "email", "Invalid request");
    List<ApiError> source = new ArrayList<>();
    source.add(error);

    ApiErrorResponse response = ApiErrorResponse.error(source);
    source.clear();

    assertThat(response.errors()).containsExactly(error);
  }

  @Test
  void errorsListCannotBeModified() {
    ApiErrorResponse response = ApiErrorResponse.error(
        List.of(new ApiError(ErrorCode.RESOURCE_NOT_FOUND, null, "Resource not found")));

    assertThatThrownBy(() -> response.errors().add(
        new ApiError(ErrorCode.INTERNAL_SERVER_ERROR, null, "Internal server error")))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
