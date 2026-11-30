package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.oauth.enums.CodeChallengeMethod;
import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "oauth_authorization_codes")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class OAuthAuthorizationCode {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(nullable = false, updatable = false)
  private UUID id;

  @Column(name = "code_hash", nullable = false, unique = true, length = 128, updatable = false)
  private String codeHash;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "oauth_client_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.RESTRICT)
  private OAuthClient oauthClient;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private User user;

  @Column(name = "redirect_uri", nullable = false, length = 2048, updatable = false)
  private String redirectUri;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(name = "scope", nullable = false, updatable = false, columnDefinition = "text")
  private String scope;

  @Column(name = "nonce", length = 255, updatable = false)
  private String nonce;

  @Column(name = "code_challenge", length = 128, updatable = false)
  private String codeChallenge;

  @Enumerated(EnumType.STRING)
  @Column(name = "code_challenge_method", length = 16, updatable = false)
  private CodeChallengeMethod codeChallengeMethod;

  @Column(name = "expires_at", nullable = false, updatable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private Instant usedAt;

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Override
  public final boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (other == null || Hibernate.getClass(this) != Hibernate.getClass(other)) {
      return false;
    }
    OAuthAuthorizationCode that = (OAuthAuthorizationCode) other;
    return id != null && id.equals(that.id);
  }

  @Override
  public final int hashCode() {
    return Hibernate.getClass(this).hashCode();
  }
}
