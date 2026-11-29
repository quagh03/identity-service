package com.huylq.identityservice.authorization.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

@Entity
@Table(name = "role_permissions")
public class RolePermission {

  @EmbeddedId
  private RolePermissionId id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("roleId")
  @JoinColumn(name = "role_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Role role;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("permissionId")
  @JoinColumn(name = "permission_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private Permission permission;

  @Column(name = "assigned_at", nullable = false, updatable = false)
  private Instant assignedAt;

  @PrePersist
  protected void onCreate() {
    if (assignedAt == null) {
      assignedAt = Instant.now();
    }
  }

}
