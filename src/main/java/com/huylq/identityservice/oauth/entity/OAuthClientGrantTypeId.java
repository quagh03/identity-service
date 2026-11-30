package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.oauth.enums.GrantType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
public class OAuthClientGrantTypeId implements Serializable {

  @Column(name = "oauth_client_id", nullable = false)
  private UUID oauthClientId;

  @Convert(converter = GrantTypeConverter.class)
  @Column(name = "grant_type", nullable = false, length = 80)
  private GrantType grantType;
}
