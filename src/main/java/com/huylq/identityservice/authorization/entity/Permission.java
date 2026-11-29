package com.huylq.identityservice.authorization.entity;

import com.huylq.identityservice.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

  @Column(name = "name", nullable = false, length = 100)
  private String name;

  @Column(name = "resource", nullable = false, length = 100)
  private String resource;

  @Column(name = "action", nullable = false, length = 50)
  private String action;

  @Column(name = "description", length = 500)
  private String description;

}
