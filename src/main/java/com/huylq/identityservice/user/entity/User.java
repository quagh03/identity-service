package com.huylq.identityservice.user.entity;

import com.huylq.identityservice.common.entity.BaseEntity;
import com.huylq.identityservice.common.enums.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User extends BaseEntity {

  @Column(name = "email", nullable = false, length = 320)
  private String email;

  @Column(name = "username", nullable = false, length = 64)
  private String username;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)
  @Column(name = "status", nullable = false, columnDefinition = "user_status")
  private UserStatus userStatus;

  @Column(name = "email_verified", nullable = false)
  private boolean emailVerified;

  @Column(name = "failed_login_attempts", nullable = false)
  private Integer failedLoginAttempts;

  @Column(name = "locked_until")
  private Instant lockedUntil;

  @Column(name = "last_login_at")
  private Instant lastLoginAt;

  @Column(name = "password_changed_at", nullable = false)
  private Instant passwordChangedAt;

  @Column(name = "deleted_at")
  private Instant deletedAt;

}
