package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "oauth_client_secret_rotations")
@Getter
@Setter
public class OAuthClientSecretRotation {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(nullable = false, updatable = false)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "oauth_client_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private OAuthClient oauthClient;

  @Column(name = "rotated_at", nullable = false, updatable = false)
  private Instant rotatedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "rotated_by")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private User rotatedBy;

  @PrePersist
  protected void onCreate() {
    if (rotatedAt == null) {
      rotatedAt = Instant.now();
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
    OAuthClientSecretRotation that = (OAuthClientSecretRotation) other;
    return id != null && id.equals(that.id);
  }

  @Override
  public final int hashCode() {
    return Hibernate.getClass(this).hashCode();
  }
}
