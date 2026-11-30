package com.huylq.identityservice.audit.entity;

import com.huylq.identityservice.audit.enums.ActorType;
import com.huylq.identityservice.audit.enums.AuditResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "audit_logs")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(nullable = false, updatable = false)
  private UUID id;

  @Column(name = "actor_id", length = 128, updatable = false)
  private String actorId;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", nullable = false, length = 32, updatable = false)
  private ActorType actorType;

  @Column(name = "action", nullable = false, length = 64, updatable = false)
  private String action;

  @Column(name = "resource", nullable = false, length = 64, updatable = false)
  private String resource;

  @Column(name = "resource_id", length = 128, updatable = false)
  private String resourceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "result", nullable = false, length = 32, updatable = false)
  private AuditResult result;

  @Column(name = "ip_address", length = 45, updatable = false)
  private String ipAddress;

  @Column(name = "user_agent", length = 512, updatable = false)
  private String userAgent;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "metadata", nullable = false, updatable = false, columnDefinition = "jsonb")
  private Map<String, Object> metadata = new HashMap<>();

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
    AuditLog that = (AuditLog) other;
    return id != null && id.equals(that.id);
  }

  @Override
  public final int hashCode() {
    return Hibernate.getClass(this).hashCode();
  }
}
