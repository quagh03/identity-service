package com.huylq.identityservice.signing.entity;

import com.huylq.identityservice.common.entity.BaseEntity;
import com.huylq.identityservice.signing.enums.SigningAlgorithm;
import com.huylq.identityservice.signing.enums.SigningKeyStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "signing_keys")
@Getter
@Setter
public class SigningKey extends BaseEntity {

  @Column(name = "kid", nullable = false, unique = true, length = 64, updatable = false)
  private String kid;

  @Enumerated(EnumType.STRING)
  @Column(name = "algorithm", nullable = false, length = 16, updatable = false)
  private SigningAlgorithm algorithm;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(name = "public_key_pem", nullable = false, updatable = false, columnDefinition = "text")
  private String publicKeyPem;

  @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
  @Column(
      name = "private_key_ciphertext",
      nullable = false,
      updatable = false,
      columnDefinition = "text")
  private String privateKeyCiphertext;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private SigningKeyStatus status;

  @Column(name = "retired_at")
  private Instant retiredAt;
}
