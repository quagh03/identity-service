package com.huylq.identityservice.user.controller;

import com.huylq.identityservice.common.enums.ErrorCode;
import com.huylq.identityservice.common.response.ApiError;
import com.huylq.identityservice.common.response.ApiErrorResponse;
import com.huylq.identityservice.common.web.ManagementApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@ManagementApi
@RequestMapping("/users")
@Slf4j
public class UserController {

  @GetMapping
  public ResponseEntity<ApiErrorResponse> demoUserGetMapping() {
    log.info("Called get user api");

    List<ApiError> errors = List.of(
        new ApiError(ErrorCode.INTERNAL_SERVER_ERROR, null, ErrorCode.INVALID_REQUEST.getMessage())
    );

    return ResponseEntity.internalServerError().body(ApiErrorResponse.error(errors));
  }

}
