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
public class OAuthScopePermissionId implements Serializable {

  @Column(name = "scope_id", nullable = false)
  private UUID scopeId;

  @Column(name = "permission_id", nullable = false)
  private UUID permissionId;
}
