package com.huylq.identityservice.token.entity;

import com.huylq.identityservice.oauth.entity.OAuthClient;
import com.huylq.identityservice.session.entity.UserSession;
import com.huylq.identityservice.token.enums.RefreshTokenIssuedVia;
import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
public class RefreshToken {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(nullable = false, updatable = false)
  private UUID id;

  @Column(name = "family_id", nullable = false, updatable = false)
  private UUID familyId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_id")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private RefreshToken parent;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "oauth_client_id")
  @OnDelete(action = OnDeleteAction.RESTRICT)
  private OAuthClient oauthClient;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "session_id")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private UserSession session;

  @Column(name = "token_hash", nullable = false, unique = true, length = 128, updatable = false)
  private String tokenHash;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(name = "scope", updatable = false, columnDefinition = "text")
  private String scope;

  @Enumerated(EnumType.STRING)
  @Column(name = "issued_via", nullable = false, length = 32, updatable = false)
  private RefreshTokenIssuedVia issuedVia;

  @Column(name = "issued_at", nullable = false, updatable = false)
  private Instant issuedAt;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "replaced_by_id")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private RefreshToken replacedBy;

  @Column(name = "reuse_detected_at")
  private Instant reuseDetectedAt;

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
    RefreshToken that = (RefreshToken) other;
    return id != null && id.equals(that.id);
  }

  @Override
  public final int hashCode() {
    return Hibernate.getClass(this).hashCode();
  }
}
