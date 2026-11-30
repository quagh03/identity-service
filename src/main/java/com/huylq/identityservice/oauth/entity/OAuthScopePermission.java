package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.authorization.entity.Permission;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "oauth_scope_permissions")
@Getter
@Setter
public class OAuthScopePermission {

  @EmbeddedId
  private OAuthScopePermissionId id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("scopeId")
  @JoinColumn(name = "scope_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private OAuthScope scope;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("permissionId")
  @JoinColumn(name = "permission_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.RESTRICT)
  private Permission permission;
}
