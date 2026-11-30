package com.huylq.identityservice.oauth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class OAuthClientAudienceId implements Serializable {

  @Column(name = "oauth_client_id", nullable = false)
  private UUID oauthClientId;

  @Column(name = "audience", nullable = false, length = 200)
  private String audience;
}
