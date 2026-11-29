package com.huylq.identityservice.authorization.entity;

import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "user_roles")
public class UserRole {

  @EmbeddedId
  private UserRoleId id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("userId")
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private User user;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("roleId")
  @JoinColumn(name = "role_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Role role;

  @Column(name = "assigned_at", nullable = false, updatable = false)
  private Instant assignedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "assigned_by")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  private User assignedBy;

  @PrePersist
  protected void onCreate() {
    if (assignedAt == null) {
      assignedAt = Instant.now();
    }
  }

}
