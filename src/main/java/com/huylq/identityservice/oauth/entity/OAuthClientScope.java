package com.huylq.identityservice.oauth.entity;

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
@Table(name = "oauth_client_scopes")
@Getter
@Setter
public class OAuthClientScope {

  @EmbeddedId
  private OAuthClientScopeId id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("oauthClientId")
  @JoinColumn(name = "oauth_client_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private OAuthClient oauthClient;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("scopeId")
  @JoinColumn(name = "scope_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.RESTRICT)
  private OAuthScope scope;
}
