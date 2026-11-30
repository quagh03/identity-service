package com.huylq.identityservice.token.entity;

import com.huylq.identityservice.oauth.entity.OAuthClient;
import com.huylq.identityservice.token.enums.AccessTokenIssuedVia;
import com.huylq.identityservice.token.enums.TokenKind;
import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "access_tokens")
@Getter
@Setter
public class AccessToken {

  @Id
  @Column(nullable = false, updatable = false)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  @OnDelete(action = OnDeleteAction.CASCADE)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "oauth_client_id")
  @OnDelete(action = OnDeleteAction.RESTRICT)
  private OAuthClient oauthClient;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "refresh_token_id")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private RefreshToken refreshToken;

  @Column(name = "subject", nullable = false, length = 255, updatable = false)
  private String subject;

  @Column(name = "authorized_party", length = 128, updatable = false)
  private String authorizedParty;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "audience", nullable = false, updatable = false, columnDefinition = "text[]")
  private List<String> audience;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(name = "scope", updatable = false, columnDefinition = "text")
  private String scope;

  @Enumerated(EnumType.STRING)
  @Column(name = "token_kind", nullable = false, length = 32, updatable = false)
  private TokenKind tokenKind;

  @Column(name = "actor_subject", length = 255, updatable = false)
  private String actorSubject;

  @Enumerated(EnumType.STRING)
  @Column(name = "issued_via", nullable = false, length = 32, updatable = false)
  private AccessTokenIssuedVia issuedVia;

  @Column(name = "issued_at", nullable = false, updatable = false)
  private Instant issuedAt;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @PrePersist
  protected void onCreate() {
    if (issuedAt == null) {
      issuedAt = Instant.now();
    }
  }

  @Override
  public final boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (other == null || Hibernate.getClass(this) != Hibernate.getClass(other)) {
      return false;
    }
    AccessToken that = (AccessToken) other;
    return id != null && id.equals(that.id);
  }

  @Override
  public final int hashCode() {
    return Hibernate.getClass(this).hashCode();
  }
}
