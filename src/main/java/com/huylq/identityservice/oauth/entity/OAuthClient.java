package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.common.entity.BaseEntity;
import com.huylq.identityservice.oauth.enums.ClientStatus;
import com.huylq.identityservice.oauth.enums.ClientType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "oauth_clients")
@Getter
@Setter
public class OAuthClient extends BaseEntity {

  @Column(name = "client_id", nullable = false, unique = true, length = 128, updatable = false)
  private String clientId;

  @Column(name = "client_name", nullable = false, length = 200)
  private String clientName;

  @Enumerated(EnumType.STRING)
  @Column(name = "client_type", nullable = false, length = 32)
  private ClientType clientType;

  @Column(name = "client_secret_hash", length = 255)
  private String clientSecretHash;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private ClientStatus status = ClientStatus.ACTIVE;

  @Column(name = "access_token_ttl_seconds", nullable = false)
  private int accessTokenTtlSeconds = 900;

  @Column(name = "refresh_token_ttl_seconds", nullable = false)
  private int refreshTokenTtlSeconds = 604800;

  @Column(name = "require_pkce", nullable = false)
  private boolean requirePkce = true;

  @Column(name = "disabled_at")
  private Instant disabledAt;
}
