package com.huylq.identityservice.mfa.entity;

import com.huylq.identityservice.common.entity.BaseEntity;
import com.huylq.identityservice.mfa.enums.MfaFactorStatus;
import com.huylq.identityservice.mfa.enums.MfaFactorType;
import com.huylq.identityservice.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "mfa_factors")
@Getter
@Setter
public class MfaFactor extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private User user;

  @Enumerated(EnumType.STRING)
  @Column(name = "factor_type", nullable = false, length = 32, updatable = false)
  private MfaFactorType factorType;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private MfaFactorStatus status;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(name = "secret_ciphertext", nullable = false, updatable = false, columnDefinition = "text")
  private String secretCiphertext;

  @Column(name = "verified_at")
  private Instant verifiedAt;

  @Column(name = "disabled_at")
  private Instant disabledAt;
}
