package com.huylq.identityservice.oauth.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.ResponseEntity;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OAuthErrorResponse(
    String error,
    @JsonProperty("error_description") String errorDescription
) {

  public static OAuthErrorResponse of(OAuthErrorCode code, String description) {
    return new OAuthErrorResponse(code.getCode(), description);
  }

  public static ResponseEntity<OAuthErrorResponse> respond(OAuthErrorCode code, String description) {
    return ResponseEntity.status(code.getStatus()).body(of(code, description));
  }

}
