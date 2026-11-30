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
@Table(name = "oauth_client_grant_types")
@Getter
@Setter
public class OAuthClientGrantType {

  @EmbeddedId
  private OAuthClientGrantTypeId id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @MapsId("oauthClientId")
  @JoinColumn(name = "oauth_client_id", nullable = false, updatable = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  private OAuthClient oauthClient;
}
