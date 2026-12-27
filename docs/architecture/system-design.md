# Identity Service — System Design RFC

**Status:** proposed, revised after security review  
**Audience:** solo implementer  
**Scope:** one Spring Boot process that acts as the OAuth 2.1 / OIDC Identity Provider for a small local microservice set

This service authenticates people, issues tokens, and publishes the public keys that other services use to trust those tokens. It is a modular monolith. One process, one PostgreSQL database, one Redis instance, Docker Compose for local work. That is enough to learn the protocol and the Spring Security internals without spending the project on cluster operations.

## Version note for this repository

The project already uses Spring Boot 4.2.1 and Java 27. That BOM ships Spring Security 7.2.1, and Authorization Server now lives inside Spring Security 7. Tutorials written for Spring Security 6 and Authorization Server 1.x will not compile unchanged:

- `OAuth2AuthorizationServerConfiguration.applyDefaultSecurity` is gone.
- The configurer is reached through `HttpSecurity.oauth2AuthorizationServer(...)`.
- PKCE (`requireProofKey`) is required by default.
- The correct starter is `spring-boot-starter-security-oauth2-authorization-server`.

The design below follows the stack this repository actually has. Where this RFC and a Spring default disagree, the RFC names the default and the setting you must change.

## Decisions locked by the security review

These choices close gaps that would otherwise block implementation or leave a stolen token usable after the design claimed it was dead.

| Topic | Decision |
|---|---|
| Public-client refresh | Keep Spring's default. `mobile-app` gets Authorization Code + PKCE and no refresh token. `web-bff` is the only client that receives refresh tokens. |
| Refresh reuse | PostgreSQL is the source of truth. Rotation and consumed-hash insert share one transaction with a row lock. Redis is a cache after commit. |
| Refresh tokens at rest | Stock `JdbcOAuth2AuthorizationService` stores raw token values. Treat the database as holding bearer secrets. Hashing JDBC rows is a later replacement. |
| Access-token revoke | Until every resource server checks the denylist, logout revokes the refresh family and leaves access tokens valid until `exp` (5 minutes). |
| Redis failure | Denylist, sessions, and login/token rate limits fail closed. Reuse detection falls back to PostgreSQL. Redis uses `noeviction`. |
| JWT `sub` / `aud` | Access-token `sub` is the user UUID, or `client_id` for M2M. Access-token `aud` is `orders-api`. Resource servers require that audience. |
| ID token lifetime | Spring `JwtGenerator` issues ID tokens for 30 minutes. Document 30 minutes unless you customize the generator. |
| Key rotation overlap | Keep a retiring key in JWKS for `max(access TTL, ID token TTL) + 60s skew + JWKS cache TTL`. |
| Account status | `JpaUserDetailsService` maps `LOCKED` and `DISABLED`. Login errors stay generic. |
| Error messages | One message catalog. Unknown user, bad password, locked, and disabled share one login message. OAuth and OIDC errors stay in protocol form. MVC exceptions go through `web.GlobalExceptionHandler`. |
| Scope grant | Custom code drops scopes the user cannot grant. Spring does not consult the permissions tables. |
| Authorize request | Require `state` always. Require `nonce` when scope includes `openid`. Require `code_challenge_method=S256`. |
| Local ports | Identity Service listens on 9000. Issuer is `http://localhost:9000`. |
| Milestone 1 users | Seed accounts. Open registration waits. |
| Spike decisions | Numbers, fixtures, and formerly open protocol choices are recorded in [spike decisions](../backlog/spikes.md). |

---

## 1. High-level architecture

Three roles stay separate, even when you run them on one laptop.

The **Identity Service (IdP)** owns users, credentials, clients, consent, signing keys, and token issuance. It is the only component that sees passwords.

The **API Gateway** is the front door for business APIs. It validates the access token, and in milestone 5 may check a Redis denylist, then forwards the request. It does not log users in.

The **Resource Server** (for example an Orders API) validates the same JWT again, then applies scope and role checks. Downstream services trust the IdP's public keys. They do not call the IdP on every request.

```mermaid
flowchart LR
  subgraph clients [Clients]
    Mobile["mobile-app"]
    BFF["web-bff"]
    M2M["orders-worker"]
  end

  subgraph idp [Identity Service :9000]
    Login["Login / consent"]
    AS["OAuth2 / OIDC endpoints"]
    JWKS["JWKS"]
  end

  GW["API Gateway :8080"]
  RS["Orders API :8081"]
  PG[(PostgreSQL)]
  RD[(Redis)]

  Mobile -->|"authorize + PKCE"| AS
  BFF -->|"authorize + PKCE"| AS
  M2M -->|"client_credentials"| AS
  Mobile -->|"Bearer JWT"| GW
  BFF -->|"Bearer JWT from BFF server"| GW
  M2M -->|"Bearer JWT"| GW
  GW --> RS
  AS --> PG
  AS --> RD
  Login --> RD
  GW -->|"JWKS cache"| JWKS
  RS -->|"JWKS cache"| JWKS
  GW -.->|"denylist from milestone 5"| RD
  RS -.->|"denylist from milestone 5"| RD
```

The browser talks to `web-bff`. The BFF holds tokens and calls the gateway. `mobile-app` is a public client: it holds a short-lived access token on the device and repeats login when that token expires.

### Why this split

A resource server that only verifies a signature can keep working if the IdP is briefly down, as long as its JWKS cache is warm and the token has not expired. That is the point of asymmetric JWTs.

Immediate logout is a different requirement. A signed JWT stays valid until `exp` unless the verifier also checks a denylist or calls introspection. Spring `/oauth2/revoke` marks tokens invalidated in `oauth2_authorization`. A JWKS-only resource server never reads that row.

This design uses short-lived access tokens (5 minutes) as the default. Early milestones stay JWKS-only and treat residual access-token lifetime as 5 minutes. Milestone 5 adds Redis denylist checks on the gateway **and** the Orders API. A denylist check that runs only on the gateway leaves a direct call to Orders API able to use a revoked token.

**Trade-off:** JWKS-only verification is simpler and survives IdP blips. It also leaves a stolen access token usable until it expires. Denylist checks close that window and make every API call depend on Redis. When the denylist is enabled, a Redis timeout rejects the request.

### Local ports

| Process | Port | Responsibility |
|---|---|---|
| Identity Service | 9000 | Login, consent, token, JWKS, userinfo, revoke, logout |
| API Gateway | 8080 | JWT validation and routing |
| Orders API | 8081 | Sample resource server |
| PostgreSQL | 5432 | Durable IAM and protocol state |
| Redis | 6379 | Sessions, rate limits, denylist cache, consumed-refresh cache |

Issuer URL for local work: `http://localhost:9000`.

Set `server.port=9000` on the Identity Service. Port 8080 is reserved for the API Gateway.

### Grants you will implement

**Authorization Code + PKCE.** The user authenticates at the IdP. The client receives a one-time code and redeems it with a `code_verifier`. PKCE binds the code to the client that started the flow, which matters for public clients that cannot keep a secret.

**Client Credentials.** A confidential service authenticates with its own client id and secret and receives an access token with no user. Use this for service-to-service calls.

**Refresh Token Rotation.** Each successful refresh returns a new refresh token and retires the previous one. If a retired token is presented again, treat that as theft and revoke the whole family. Only `web-bff` receives refresh tokens in the first working build.

### Grants you will leave out

**Resource Owner Password Credentials** asks the client to collect the user's password. The IdP cannot show a real login UI, cannot run a clean consent step, and cannot add MFA later without changing every client. Any client that can phish a password can mint tokens.

**Implicit** returns tokens in the redirect URL. Those tokens leak through browser history, logs, and referrer headers. The flow also has no refresh token, so clients were pushed toward long-lived access tokens. Authorization Code + PKCE replaces it for SPAs and mobile apps.

OAuth 2.1 keeps Authorization Code + PKCE, Client Credentials, and Refresh Token. Device Code, Token Exchange, DPoP, and mTLS exist in Spring, and you can ignore them until the core flows work.

### Client types for this project

Register three clients and keep their policies distinct.

| Client | Type | Grants | Notes |
|---|---|---|---|
| `web-bff` | Confidential | `authorization_code`, `refresh_token` | Browser app talks to its own backend. Tokens stay on the server. PKCE still on. Refresh rotation on. |
| `mobile-app` | Public | `authorization_code` | `client_authentication_method=none`, PKCE required. No refresh token. User logs in again when the access token expires. |
| `orders-worker` | Confidential | `client_credentials` | No user, no refresh token. Scopes such as `orders.read`. |

Spring refuses to issue a refresh token to a public client in `OAuth2RefreshTokenGenerator`. `PublicClientAuthenticationConverter` authenticates a public client only on an `authorization_code` request that includes `code_verifier`. A later refresh with `client_id` and no secret fails client authentication. Overriding the generator alone is not enough.

A later ADR may add public-client refresh only together with a custom refresh-grant client authentication converter and provider. Until then, keep the Spring default.

First-party clients can set `requireAuthorizationConsent=false` until the consent page exists. Spring's default is already false.

### Trust boundaries

| Boundary | What crosses it | What must be checked |
|---|---|---|
| Browser to IdP | Login form, consent, session cookie | CSRF, session fixation, PKCE `S256`, `state`, `nonce` on OIDC, redirect URI match |
| Client to token endpoint | Code + verifier, refresh token, or client credentials | Client auth, PKCE, one-time code, refresh family |
| Client to gateway | Bearer access token | RS256 signature, `iss`, `aud=orders-api`, `exp` with 60s skew, denylist when enabled |
| Gateway to resource server | Forwarded bearer token | Same JWT checks plus scope and role authorization |

---

## 2. Project structure and package layout

Keep one Gradle module. Split by domain, then by layer inside each domain. You should be able to open a package and know whether you are looking at HTTP, security wiring, or persistence.

```text
com.huylq.identityservice
├── IdentityServiceApplication.java
├── config
│   ├── SecurityConfig.java              // two SecurityFilterChain beans
│   ├── AuthorizationServerConfig.java   // AS beans: clients, JWKSource, token customizer
│   ├── RedisConfig.java
│   └── ClockConfig.java
├── identity                             // users, login support
│   ├── api
│   │   └── LoginPageController.java
│   ├── domain
│   │   ├── UserAccount.java
│   │   ├── Role.java
│   │   └── Permission.java
│   ├── persistence
│   └── service
│       └── JpaUserDetailsService.java   // maps LOCKED / DISABLED
├── rbac
│   ├── domain
│   └── service
│       └── AuthorityMapper.java          // roles/permissions -> GrantedAuthority and JWT claims
├── oauth
│   ├── client
│   │   └── Jdbc client wiring / seed
│   ├── token
│   │   ├── JwtClaimCustomizer.java      // sub, aud, later roles
│   │   └── TokenRevocationService.java
│   ├── refresh
│   │   ├── RefreshTokenFamilyService.java
│   │   └── ReuseDetectingAuthorizationService.java
│   └── key
│       ├── SigningKeyService.java
│       └── RotatingJwkSource.java
├── session
│   └── logout support                   // revoke refresh family on POST /logout
├── audit
│   └── AuditEventService.java
└── web
    ├── GlobalExceptionHandler.java     // MVC / unexpected errors only
    ├── LoginAuthenticationFailureHandler.java
    └── rate-limit filter
```

User-visible text lives in `src/main/resources/messages.properties`. Java code refers to message keys, not inline English strings.

Put Flyway scripts in `src/main/resources/db/migration`. Put Thymeleaf or plain HTML login and consent pages in `src/main/resources/templates`. The IdP needs a real browser login page because Authorization Code is a redirect flow.

Suggested local modules later, still as separate repos or sibling folders, rather than a premature multi-module Maven build:

- `api-gateway` — Spring Cloud Gateway with `spring-boot-starter-security-oauth2-resource-server`
- `orders-api` — the same resource-server starter, plus method security

Add those only in milestone 5. Until then, `curl` and a JWT debugger are enough.

`docker-compose.yaml` in this repo is currently empty. Fill it with PostgreSQL 16 and Redis 7, named volumes, healthchecks, and Redis `maxmemory-policy noeviction`. Run the Spring app on the host while you are learning so restart and debug stay simple.

Defer `PublicClientRefreshTokenGenerator`, open registration, introspection, and a Redis JWKS cache.

---

## 3. Database schema and cache design

PostgreSQL holds anything you need after a restart: users, RBAC, clients, authorizations, keys, refresh families, audit. Redis holds anything that should disappear on a timer. Redis is never the source of truth for refresh reuse.

Spring's JDBC adapters expect specific table names. Use those tables as-is, with PostgreSQL types (`text` instead of `blob`). Put your own IAM tables beside them. Fighting `JdbcRegisteredClientRepository` on day one teaches JDBC mapping, and it also hides the protocol while you are still learning it.

Set `spring.jpa.hibernate.ddl-auto=validate` (or `none`) so Hibernate does not invent a second schema beside Flyway.

### 3.1 IAM tables

```sql
CREATE TABLE users (
    id              UUID PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    status          VARCHAR(32)  NOT NULL, -- ACTIVE, LOCKED, DISABLED
    failed_logins   INT          NOT NULL DEFAULT 0,
    locked_until    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE roles (
    id          UUID PRIMARY KEY,
    name        VARCHAR(64) NOT NULL UNIQUE, -- USER, ADMIN
    description VARCHAR(255)
);

CREATE TABLE permissions (
    id          UUID PRIMARY KEY,
    code        VARCHAR(64) NOT NULL UNIQUE, -- orders.read, orders.write
    description VARCHAR(255)
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id),
    role_id UUID NOT NULL REFERENCES roles(id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id),
    permission_id UUID NOT NULL REFERENCES permissions(id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_status ON users (status);
```

Hash passwords with Argon2id and the delegating encoder, which stores the `{argon2}` prefix. Keep `{bcrypt}` verification for migration. Never log the raw password or the hash. Store client secrets with the same encoder. Do not use `{noop}` outside a throwaway test.

`JpaUserDetailsService` maps account status:

- `ACTIVE` → enabled and unlocked
- `LOCKED`, or `locked_until` in the future → `accountNonLocked=false`
- `DISABLED` → `enabled=false`

Milestone 1 uses Redis rate limits on `/login`: 10 failures per IP per 15 minutes, and 10 failures per username per 15 minutes. After 10 consecutive failures on an existing user, set `locked_until` for 15 minutes. `LOCKED` remains a manual status. Return the same error for unknown user, bad password, locked account, and disabled account.

Map OAuth scopes to permissions with a small table or a static map in code:

| Scope | Meaning | Typical permission |
|---|---|---|
| `openid` | OIDC identity | none |
| `profile` | username, basic profile | none |
| `orders.read` | Read orders | `orders.read` |
| `orders.write` | Mutate orders | `orders.write` |

A user may hold `orders.write` in RBAC and still fail an API call if the client was never granted that scope. Spring issues requested scopes when the client is allowed those scopes. It does not read `permissions`. Add an authorization validator or token customizer that drops scopes the user cannot grant. `openid` and `profile` need no RBAC permission.

Seed users in Flyway for early milestones. Open registration waits until login, PKCE, and token issuance work.

### 3.2 Spring Authorization Server tables

Copy the official scripts from the Authorization Server jar and change `blob` to `text` for PostgreSQL.

```sql
CREATE TABLE oauth2_registered_client (
    id                            VARCHAR(100) PRIMARY KEY,
    client_id                     VARCHAR(100) NOT NULL,
    client_id_issued_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    client_secret                 VARCHAR(200),
    client_secret_expires_at      TIMESTAMPTZ,
    client_name                   VARCHAR(200) NOT NULL,
    client_authentication_methods VARCHAR(1000) NOT NULL,
    authorization_grant_types     VARCHAR(1000) NOT NULL,
    redirect_uris                 VARCHAR(1000),
    post_logout_redirect_uris     VARCHAR(1000),
    scopes                        VARCHAR(1000) NOT NULL,
    client_settings               VARCHAR(2000) NOT NULL,
    token_settings                VARCHAR(2000) NOT NULL
);

CREATE UNIQUE INDEX idx_oauth2_registered_client_client_id
    ON oauth2_registered_client (client_id);

CREATE TABLE oauth2_authorization (
    id                            VARCHAR(100) PRIMARY KEY,
    registered_client_id          VARCHAR(100) NOT NULL,
    principal_name                VARCHAR(200) NOT NULL,
    authorization_grant_type      VARCHAR(100) NOT NULL,
    authorized_scopes             VARCHAR(1000),
    attributes                    TEXT,
    state                         VARCHAR(500),
    authorization_code_value      TEXT,
    authorization_code_issued_at  TIMESTAMPTZ,
    authorization_code_expires_at TIMESTAMPTZ,
    authorization_code_metadata   TEXT,
    access_token_value            TEXT,
    access_token_issued_at        TIMESTAMPTZ,
    access_token_expires_at       TIMESTAMPTZ,
    access_token_metadata         TEXT,
    access_token_type             VARCHAR(100),
    access_token_scopes           VARCHAR(1000),
    oidc_id_token_value           TEXT,
    oidc_id_token_issued_at       TIMESTAMPTZ,
    oidc_id_token_expires_at      TIMESTAMPTZ,
    oidc_id_token_metadata        TEXT,
    refresh_token_value           TEXT,
    refresh_token_issued_at       TIMESTAMPTZ,
    refresh_token_expires_at      TIMESTAMPTZ,
    refresh_token_metadata        TEXT,
    user_code_value               TEXT,
    user_code_issued_at           TIMESTAMPTZ,
    user_code_expires_at          TIMESTAMPTZ,
    user_code_metadata            TEXT,
    device_code_value             TEXT,
    device_code_issued_at         TIMESTAMPTZ,
    device_code_expires_at        TIMESTAMPTZ,
    device_code_metadata          TEXT
);

CREATE INDEX idx_oauth2_authorization_code
    ON oauth2_authorization (authorization_code_value);
CREATE INDEX idx_oauth2_authorization_access
    ON oauth2_authorization (access_token_value);
CREATE INDEX idx_oauth2_authorization_refresh
    ON oauth2_authorization (refresh_token_value);
CREATE INDEX idx_oauth2_authorization_state
    ON oauth2_authorization (state);

CREATE TABLE oauth2_authorization_consent (
    registered_client_id VARCHAR(100) NOT NULL,
    principal_name       VARCHAR(200) NOT NULL,
    authorities          VARCHAR(1000) NOT NULL,
    PRIMARY KEY (registered_client_id, principal_name)
);
```

`oauth2_authorization` is the protocol ledger. After a code exchange you can `SELECT` the row and see the code marked consumed, the access token metadata, and the current refresh token. That visibility is worth more, while learning, than a custom Redis store.

The stock JDBC implementation stores authorization codes, access tokens, and refresh tokens in raw form so it can look them up. A dump of this table yields usable bearer secrets. For a local learning IdP that is acceptable. For anything shared, replace the JDBC service, store only hashes, and look up by hash. Hashing a side table does not protect tokens that still sit in `refresh_token_value`.

Spring does not delete expired authorization rows. Add a scheduled job that removes expired `oauth2_authorization` rows and expired `consumed_refresh_token` rows.

### 3.3 Signing keys, refresh families, audit

```sql
CREATE TABLE signing_key (
    kid              VARCHAR(64) PRIMARY KEY,
    algorithm        VARCHAR(16)  NOT NULL DEFAULT 'RS256',
    public_jwk       TEXT         NOT NULL,
    private_jwk_enc  TEXT         NOT NULL,
    status           VARCHAR(16)  NOT NULL, -- ACTIVE, RETIRING, RETIRED
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    retire_after     TIMESTAMPTZ
);

CREATE TABLE refresh_token_family (
    id                   UUID PRIMARY KEY,
    authorization_id     VARCHAR(100) NOT NULL,
    user_id              UUID,
    client_id            VARCHAR(100) NOT NULL,
    current_token_hash   VARCHAR(64)  NOT NULL,
    status               VARCHAR(16)  NOT NULL, -- ACTIVE, REVOKED
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    revoked_at           TIMESTAMPTZ,
    revoke_reason        VARCHAR(64)
);

CREATE TABLE consumed_refresh_token (
    token_hash   VARCHAR(64) PRIMARY KEY,
    family_id    UUID        NOT NULL REFERENCES refresh_token_family(id),
    consumed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_refresh_family_auth
    ON refresh_token_family (authorization_id);
CREATE INDEX idx_consumed_refresh_family
    ON consumed_refresh_token (family_id);

CREATE TABLE audit_event (
    id          UUID PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    actor       VARCHAR(200),
    action      VARCHAR(64)  NOT NULL,
    client_id   VARCHAR(100),
    ip          VARCHAR(64),
    detail      TEXT
);
```

Store SHA-256 hashes of refresh tokens in the family tables. Those hashes support reuse detection. They do not replace the plaintext values in `oauth2_authorization` while the stock JDBC service is in use.

Milestone 2 persists one RSA key. Loading the private JWK from an environment variable or a local file is enough for local work. Before any shared environment, encrypt `private_jwk_enc` with AES-GCM and a 256-bit key from `IDENTITY_KEY_ENCRYPTION_SECRET`. Generating a new RSA key on every boot invalidates every token on restart, which will confuse you as soon as a resource server is involved.

### 3.4 Redis keys, TTLs, and failure policy

| Key | Value | TTL | Why Redis | If Redis is down |
|---|---|---|---|---|
| servlet session, or `spring:session:sessions:{id}` | IdP login session | 30 min idle | Logout; Redis sessions wait until a second IdP instance | Fail closed: login cannot proceed |
| `rt:consumed:{sha256(token)}` | `family_id` | remaining refresh TTL | Cache after PostgreSQL commit | Fall back to `consumed_refresh_token` |
| `denylist:jti:{jti}` | reason | remaining access TTL | Immediate access-token revoke, milestone 5 | Fail closed when denylist checks are enabled |
| `rl:login:{ip}` and `rl:login:user:{username}` | counter | 15 min | Slow password guessing | Fail closed on `/login` |
| `rl:token:{client_id}` | counter | 1 min | Token endpoint abuse | Fail closed on `/oauth2/token` |

Authorization codes stay in PostgreSQL. A Redis code key is an optional later exercise. Do not put a JWKS cache in Redis; Nimbus already caches JWKS on the resource server.

Use Redis `SET key value EX ttl NX` only as a cache write after the PostgreSQL transaction commits. The first writer wins. A second writer that sees the key already present still confirms the hash in PostgreSQL before treating the event as reuse.

Milestone 1 can keep servlet sessions in process. Add Spring Session Redis before a second IdP instance. If the gateway later shares this Redis, give it a user that can `GET` `denylist:jti:*` and nothing else. Session keys must stay unreadable to the gateway.

**Storage split:** keep protocol rows in PostgreSQL so you can inspect them while learning. Use Redis for denylist, rate limits, optional sessions, and a consumed-refresh cache. PostgreSQL remains authoritative for reuse detection.

Configure Redis with `maxmemory-policy noeviction` so denylist and rate-limit keys cannot disappear under memory pressure.

---

## 4. Sequence flows

### 4.1 Authorization Code + PKCE

```mermaid
sequenceDiagram
  autonumber
  participant U as User
  participant C as Client
  participant IdP as Identity Service
  participant DB as PostgreSQL
  participant Sess as Session store

  C->>C: Create code_verifier and code_challenge S256
  C->>IdP: GET /oauth2/authorize?response_type=code&client_id&redirect_uri&scope&state&nonce&code_challenge&code_challenge_method=S256
  IdP->>IdP: Validate client, redirect_uri, state, nonce, PKCE S256
  alt No IdP session
    IdP->>U: Redirect /login
    U->>IdP: POST username and password
    IdP->>DB: Load user, check status, verify hash
    IdP->>Sess: Create login session
  end
  opt Consent required
    IdP->>U: Consent page
    U->>IdP: Approve scopes
  end
  IdP->>DB: Insert oauth2_authorization with code, 60s TTL
  IdP->>C: Redirect redirect_uri?code&state
  C->>C: Reject callback if state does not match
  C->>IdP: POST /oauth2/token grant_type=authorization_code&code&redirect_uri&code_verifier
  IdP->>IdP: Hash verifier, compare to stored challenge
  IdP->>DB: Consume code, store tokens
  IdP->>C: access_token, id_token, refresh_token only for web-bff
```

Walk through the checks in order, because each one exists to stop a specific attack.

1. The client creates a high-entropy `code_verifier` and sends only `BASE64URL(SHA256(verifier))` as `code_challenge`.
2. The IdP rejects the authorize request if `client_id` is unknown, `state` is missing, `nonce` is missing on an `openid` request, `redirect_uri` does not match, PKCE is missing, or `code_challenge_method` is not `S256`.
3. Redirect URI matching is exact string equality for non-loopback URIs, including scheme, host, port, and path. Spring allows any port on `127.0.0.1` and `::1`. `localhost` is not treated as loopback. Register native clients with `http://127.0.0.1/...`.
4. If the browser has no IdP session, `OAuth2AuthorizationEndpointFilter` fails closed and the entry point redirects to `/login`.
5. After login, the authorization provider issues a one-time code bound to client, redirect URI, user, scopes, and code challenge. Drop scopes the user cannot grant before issuing the code.
6. The client rejects a callback whose `state` does not match the value it stored. The client redeems the code at `/oauth2/token` with the original `code_verifier`.
7. The IdP marks the code consumed. A second valid redemption fails with `invalid_grant`. Spring 7.2.1 also invalidates tokens already issued from that code. Denylist the access-token `jti` when denylist writes are enabled.
8. `nonce` is copied into the ID token. The client must reject an ID token whose `nonce` does not match.

Spring treats `state` as recommended and copies `nonce` only when present. This IdP requires both. Spring already rejects `plain` and a missing `code_challenge_method` when a challenge is present.

Spring's default authorization-code TTL is 5 minutes. Set `authorizationCodeTimeToLive` to 60 seconds on every client that uses the code grant.

Concurrent code redemption is guarded by Spring's in-memory `OAuth2TokenSingleUseRegistry`. That is enough for one IdP process. A second instance needs a distributed registry.

### 4.2 Refresh token rotation and reuse detection

Only `web-bff` uses this flow in the first working build.

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant IdP as Identity Service
  participant DB as PostgreSQL
  participant RD as Redis

  C->>IdP: POST /oauth2/token grant_type=refresh_token&refresh_token=RT1
  IdP->>DB: BEGIN; lock authorization row for RT1
  alt RT1 is current and family ACTIVE
    IdP->>DB: Insert consumed hash(RT1); store RT2; COMMIT
    IdP->>RD: SET rt:consumed:hash(RT1) after commit
    IdP->>C: new access_token + RT2
  else RT1 hash found in consumed_refresh_token
    IdP->>DB: Revoke family, delete authorization
    IdP->>RD: Denylist outstanding access token jti values when denylist is enabled
    IdP->>C: invalid_grant
  else Concurrent loser or unknown or expired
    IdP->>C: invalid_grant
  end
```

Set `TokenSettings.reuseRefreshTokens(false)` on `web-bff`. Spring then issues a new refresh token on each refresh. Spring's default is `true`. Spring does **not** remember retired tokens, so reuse detection is your code.

Spring 7.2.1 already serializes concurrent refresh of the same token inside one process with `OAuth2TokenSingleUseRegistry`. The loser gets `invalid_grant`. That registry is in-memory. The PostgreSQL lock is still required so a crash or a later replay cannot skip the consumed-hash record.

Implement reuse detection by decorating `OAuth2AuthorizationService`. Keep the decorator thin:

1. Leave code and access-token lookup on JDBC.
2. On refresh, run one transaction: `SELECT` the authorization row `FOR UPDATE`, insert `consumed_refresh_token`, save RT2 as current, commit.
3. After commit, write `rt:consumed:{hash}` to Redis.
4. On `findByToken` for a refresh token, if JDBC misses, look up the hash in Redis, then in `consumed_refresh_token` if Redis misses or errors.
5. If the consumed hash exists, revoke the family: set `refresh_token_family.status=REVOKED`, remove the `oauth2_authorization` row, denylist access-token `jti` values you still know about when denylist writes are enabled, and write an audit event.
6. Return null so the token endpoint answers `invalid_grant`. Returning the authorization for a consumed token lets Spring answer `invalid_grant` without family revocation.

Reuse means either the attacker or the legitimate client is holding a retired token. You cannot tell which one, so you kill the family and force a new login. A client that retries an old refresh token after a timeout will also lose the family. Document that for `web-bff`.

Refresh tokens for `client_credentials` are unnecessary. Machine clients can authenticate again with their secret. `mobile-app` does not receive a refresh token.

Spring's default refresh-token TTL is 60 minutes. Set `refreshTokenTimeToLive` to 8 hours for local work.

### 4.3 Resource server validates a JWT via JWKS

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant GW as API Gateway
  participant RS as Orders API
  participant IdP as Identity Service

  C->>GW: GET /orders Authorization Bearer AT
  GW->>GW: Read kid from JWT header
  alt JWKS cache miss or unknown kid
    GW->>IdP: GET /oauth2/jwks
    IdP-->>GW: { keys: [ current, retiring ] }
  end
  GW->>GW: Verify RS256, iss, aud, exp with 60s skew
  opt Milestone 5 denylist
    GW->>GW: Redis GET denylist:jti:{jti}; fail closed on Redis error
  end
  GW->>RS: Forward request with same bearer token
  RS->>RS: Repeat signature, iss, aud, exp checks
  opt Milestone 5 denylist
    RS->>RS: Redis GET denylist:jti:{jti}; fail closed on Redis error
  end
  RS->>RS: Require SCOPE_orders.read
  RS-->>C: 200 or 401/403
```

The resource server never sends the JWT back to the IdP for a normal request. Nimbus fetches JWKS, caches it, and verifies the signature with the public key named by `kid`.

Validate at least:

- signature algorithm is RS256, and `alg=none` is rejected
- `iss` equals `http://localhost:9000`
- `aud` contains `orders-api`
- `exp` is in the future, with 60 seconds of clock skew
- required scope is present

Spring resource-server JWT validation does not check `aud` unless you configure required audiences. Set `spring.security.oauth2.resourceserver.jwt.audiences=orders-api` on the gateway and Orders API.

Reject an ID token presented as an API bearer token. ID tokens carry `aud` equal to the client id. Access tokens carry `aud=orders-api`.

The gateway check is a coarse filter. The resource server still validates, because a request that bypasses the gateway must still fail closed.

`GET /.well-known/openid-configuration` advertises `jwks_uri`, `token_endpoint`, `authorization_endpoint`, and `userinfo_endpoint`. Spring clients can start from the issuer URI and discover the rest.

Spring's default JWKS path is `/oauth2/jwks`. Resource servers should follow `jwks_uri` from discovery. A `/.well-known/jwks.json` alias can wait.

### 4.4 Logout and revocation

Browser logout has two layers.

1. End the IdP session (`POST /logout`) so the next authorize request asks for credentials again.
2. Revoke tokens. Spring form logout only invalidates the session. Add a logout success handler that revokes the user's refresh families. The client may also call `POST /oauth2/revoke` with the refresh token.

Until milestone 5 denylist checks exist on every resource server, logout does not kill an already issued access token. The residual window is the access-token TTL, 5 minutes.

OIDC RP-Initiated Logout is `GET /connect/logout` with `id_token_hint` and `post_logout_redirect_uri`. Enable it after refresh rotation and session logout work. Register `postLogoutRedirectUri` on the client and match it exactly. The protocol rules are in SPIKE-03.

Single Logout across many apps is a larger protocol (front-channel or back-channel). For this project, revoke the refresh family, clear the IdP session, and denylist current access-token `jti` values once denylist checks are on. Other apps discover the logout the next time they refresh or when their access token expires.

Leave `/oauth2/introspect` disabled until a resource server cannot verify JWTs locally.

### 4.5 Revocation model

| Event | Immediate effect | Residual window |
|---|---|---|
| Access token expires | Resource servers reject `exp` | None |
| Logout or `/oauth2/revoke` before denylist | Refresh family revoked | Access token valid until `exp`, up to 5 minutes |
| Logout or `/oauth2/revoke` with denylist on every verifier | Refresh family revoked, `jti` denylisted | None if Redis is up; requests fail closed if Redis is down |
| Refresh reuse detected | Whole family revoked | Outstanding access tokens until `exp`, or until denylist if enabled |
| Authorization code replay | Spring invalidates tokens issued from that code | Access token valid until `exp` unless denylist is enabled |
| JWKS-only resource server | Signature still valid until `exp` | Up to access token TTL |

---

## 5. Spring Security internals guide

Spring Security is a chain of servlet filters. Each `SecurityFilterChain` decides whether it matches the request. The first matching chain handles it.

You will run two chains.

**Chain 1, Authorization Server.** Matches protocol endpoints through `authorizationServer.getEndpointsMatcher()`. It handles `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`, `/oauth2/revoke`, `/.well-known/**`, and the OIDC endpoints. Leave introspection off.

**Chain 2, application.** Matches everything else: `/login`, `/oauth2/consent`, static assets. This chain uses form login and a server-side session. `/register` stays closed until registration is in scope.

If an unauthenticated browser hits `/oauth2/authorize`, chain 1 throws an authentication entry-point redirect to `/login`, which chain 2 serves. After a successful form login, the saved request sends the browser back to `/oauth2/authorize`.

Keep CSRF enabled on login and consent. Confirm in the TRACE log that the Authorization Server configurer ignores CSRF on token, revoke, and JWKS. Change the session id on login to stop session fixation.

### 5.1 What happens on form login

1. `UsernamePasswordAuthenticationFilter` reads the form post and builds a `UsernamePasswordAuthenticationToken` with `authenticated=false`.
2. `ProviderManager`, the usual `AuthenticationManager`, finds `DaoAuthenticationProvider`.
3. `DaoAuthenticationProvider` calls your `UserDetailsService`, then `PasswordEncoder.matches`. It also rejects locked and disabled accounts when `UserDetails` reports them.
4. On success it returns an authenticated token with `ROLE_USER` and any other authorities.
5. `SecurityContextHolder` stores that authentication. The session cookie is how the next request recovers it, through `SecurityContextHolderFilter` plus the session repository.
6. `AuthorizationFilter` then allows `/oauth2/authorize` to continue.

Turn on `logging.level.org.springframework.security=TRACE` for one login and read the filter order. That log is the textbook.

### 5.2 Authorization Server filters and providers

| Endpoint | Filter | Converter / provider |
|---|---|---|
| Client auth on token and revoke | `OAuth2ClientAuthenticationFilter` | `ClientSecretBasicAuthenticationProvider`, `PublicClientAuthenticationProvider`, and related providers |
| `GET/POST /oauth2/authorize` | `OAuth2AuthorizationEndpointFilter` | `OAuth2AuthorizationCodeRequestAuthenticationProvider`, `OAuth2AuthorizationConsentAuthenticationProvider` |
| `POST /oauth2/token` | `OAuth2TokenEndpointFilter` | `OAuth2AuthorizationCodeAuthenticationProvider`, `OAuth2RefreshTokenAuthenticationProvider`, `OAuth2ClientCredentialsAuthenticationProvider` |
| `GET /oauth2/jwks` | `NimbusJwkSetEndpointFilter` | reads `JWKSource` |
| `POST /oauth2/revoke` | `OAuth2TokenRevocationEndpointFilter` | `OAuth2TokenRevocationAuthenticationProvider` |
| OIDC `/userinfo` | OIDC userinfo filter | needs `.oidc(...)` enabled |
| OIDC logout | `OidcLogoutEndpointFilter` | `OidcLogoutAuthenticationProvider` |

`PublicClientAuthenticationProvider` authenticates `mobile-app` on the code grant with PKCE. It does not authenticate a public-client refresh.

The pattern is the same on every endpoint. The filter converts the HTTP request into an `Authentication`. The `AuthenticationManager` picks a provider. The provider talks to `RegisteredClientRepository` and `OAuth2AuthorizationService`. A success handler writes the OAuth response.

You rarely write a filter. You implement or decorate a provider, a repository, a token customizer, or a generator.

### 5.3 Beans you must declare

```java
@Bean
@Order(1)
SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
    http
        .oauth2AuthorizationServer(authorizationServer -> {
            http.securityMatcher(authorizationServer.getEndpointsMatcher());
            authorizationServer.oidc(Customizer.withDefaults());
        })
        .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
            new LoginUrlAuthenticationEntryPoint("/login"),
            new MediaTypeRequestMatcher(MediaType.TEXT_HTML)
        ));
    return http.build();
}

@Bean
@Order(2)
SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/login", "/actuator/health").permitAll()
            .anyRequest().authenticated())
        .formLogin(Customizer.withDefaults())
        .logout(logout -> logout.logoutSuccessHandler(tokenRevokingLogoutSuccessHandler));
    return http.build();
}
```

Also declare:

- `RegisteredClientRepository` → `JdbcRegisteredClientRepository`
- `OAuth2AuthorizationService` → JDBC first; reuse-detecting decorator in milestone 4
- `OAuth2AuthorizationConsentService` → `JdbcOAuth2AuthorizationConsentService`
- `JWKSource<SecurityContext>` → persisted key source; rotating source after JWKS verification works
- `JwtDecoder` → `OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource)`
- `AuthorizationServerSettings` → issuer `http://localhost:9000`
- `UserDetailsService` → load from `users` and RBAC tables, including lock and disabled flags
- `PasswordEncoder` → delegating encoder

Declare the JDBC services as beans yourself. The configurer can create in-memory defaults that vanish on restart and cannot be injected into a custom consent controller.

Set these `TokenSettings` on every seeded client that uses them:

- `authorizationCodeTimeToLive(Duration.ofSeconds(60))`
- `accessTokenTimeToLive(Duration.ofMinutes(5))`
- `refreshTokenTimeToLive(Duration.ofHours(8))` on `web-bff`
- `reuseRefreshTokens(false)` on `web-bff`

Spring defaults are code 5 minutes, refresh 60 minutes, and `reuseRefreshTokens=true`.

### 5.4 Token issuance internals

When `/oauth2/token` succeeds, the grant provider asks `OAuth2TokenGenerator` for tokens.

- `JwtGenerator` builds the access token and, for OIDC, the ID token. It needs a `JwtEncoder`, which needs your `JWKSource`. Default access-token `aud` is the client id. Default `sub` is `principal.getName()`. Default ID token lifetime is 30 minutes.
- `OAuth2RefreshTokenGenerator` builds an opaque refresh token. It returns null for public clients on the authorization-code grant. Leave that default in place.
- `OAuth2TokenCustomizer<JwtEncodingContext>` is where you set `sub`, `aud`, and later `roles`.

```java
@Bean
OAuth2TokenCustomizer<JwtEncodingContext> jwtCustomizer(AuthorityMapper authorities) {
    return context -> {
        if (OidcParameterNames.ID_TOKEN.equals(context.getTokenType().getValue())) {
            context.getClaims().subject(authorities.userId(context.getPrincipal()));
            return;
        }
        var authentication = context.getPrincipal();
        context.getClaims().subject(authorities.subject(authentication));
        context.getClaims().audience(List.of("orders-api"));
        context.getClaims().claim("roles", authorities.roles(authentication));
    };
}
```

`authorities.subject` returns the user UUID for a user login and `client_id` for client credentials. Keep access tokens small. Put `scope` in the access token first. Add roles after method security exists. Leave permission codes, email, and profile details to `/userinfo` or a later claim set.

Drop scopes the user cannot grant before the token is issued. The customizer is the wrong place to invent scopes the authorization row does not contain.

### 5.5 JWT claims

| Claim | Access token | ID token |
|---|---|---|
| `iss` | `http://localhost:9000` | Same issuer |
| `sub` | User UUID, or `client_id` for M2M | User UUID |
| `aud` | `orders-api` | Client id |
| `exp` / `iat` / `jti` | Required | Required |
| `scope` | Granted OAuth scopes after RBAC intersection | Usually omitted |
| `roles` | RBAC role names, after milestone 3 | Optional |
| `nonce` | Omitted | Echoed from authorize request; required for `openid` |

### 5.6 Where PKCE is enforced

`ClientSettings.requireProofKey(true)` is the default in Authorization Server 7. `OAuth2AuthorizationCodeRequestAuthenticationProvider` rejects an authorize request that lacks `code_challenge`. If a challenge is present, Spring requires `code_challenge_method=S256`. `OAuth2AuthorizationCodeAuthenticationProvider` later checks `code_verifier` against the stored challenge. Keep `requireProofKey` true for confidential clients as well. OAuth 2.1 expects PKCE on the authorization code grant for every client type.

### 5.7 Key rotation

Milestone 2 persists one RSA key and publishes it in JWKS. Rotate after resource servers can verify a token across restart.

When you rotate: generate a new RSA key, mark it `ACTIVE`, keep the previous key in `RETIRING`, then mark it `RETIRED` and drop it from JWKS. Resource servers cache JWKS and refresh when they see an unknown `kid`.

Publish both the active key and any retiring key in the JWKS document. Sign new tokens only with the active key.

Keep the retiring key published for:

`max(access token TTL, ID token TTL) + 60s clock skew + JWKS cache TTL`

With the defaults in this RFC, that is `max(5 minutes, 30 minutes) + 60 seconds +` the resource server's JWKS cache TTL. Retiring after the access-token TTL alone will break ID token validation.

### 5.8 Resource server side, for milestone 5

A resource server uses a third chain shape:

```java
http.oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
```

`BearerTokenAuthenticationFilter` extracts the bearer token. `JwtAuthenticationProvider` uses `JwtDecoder`, which uses `NimbusJwtDecoder.withJwkSetUri(...)`. Configure issuer and required audience `orders-api`. The resulting `JwtAuthenticationToken` carries `SCOPE_orders.read` authorities derived from the `scope` claim. Method security then uses `@PreAuthorize("hasAuthority('SCOPE_orders.read')")`.

If you also want role checks, add a `JwtAuthenticationConverter` that maps the `roles` claim to `ROLE_ADMIN` authorities.

When denylist checks are enabled, both the gateway and Orders API query Redis and fail closed on Redis errors.

### 5.9 Secure coding rules that belong in this service

- Compare non-loopback redirect URIs with exact string equality. Document Spring's any-port rule for `127.0.0.1` and `::1`.
- Use `S256` for PKCE. Reject `plain` and a missing method.
- Require `state` on authorize. Require `nonce` on `openid` authorize.
- Bind authorization codes to client id and redirect URI, and consume them once. Treat code replay as a revoke of tokens issued from that code.
- Rate-limit `/login` and `/oauth2/token`. Fail closed if Redis is down.
- Return the same login error for unknown user, bad password, locked account, and disabled account. Use message key `auth.login.failed`.
- Set `HttpOnly`, `Secure` in any non-local profile, and `SameSite=Lax` on the session cookie.
- Keep CSRF enabled on the login and consent forms.
- Never put a refresh token in a URL.
- Log `jti`, client id, and user id. Do not log tokens, codes, verifiers, or passwords.
- Do not expose OpenAPI on the IdP in early milestones.
- Keep protocol errors in OAuth or OIDC form. Do not wrap `/oauth2/token`, `/oauth2/authorize`, `/oauth2/revoke`, JWKS, or discovery failures in the application error body.
- Do not send stack traces, SQL, password hashes, tokens, or account-status names to the client.

### 5.10 Messages and global exception handling

This IdP has three error channels. A single JSON envelope on every failure would break browser login and OAuth clients.

| Channel | Who handles it | Client-visible shape |
|---|---|---|
| Form login and the application filter chain | `AuthenticationFailureHandler`, authentication entry point, access-denied handler | HTML login page or redirect. Message key `auth.login.failed` for unknown user, bad password, `LOCKED`, and `DISABLED`. |
| Authorization Server and OIDC endpoints | Spring Authorization Server filters | OAuth / OIDC error form: `error`, `error_description`, and the matching HTTP status. |
| MVC controllers and unexpected application errors | `web.GlobalExceptionHandler` | Browser: HTML error page or redirect using a catalog message. JSON clients: RFC 9457 `application/problem+json`. |

`@ControllerAdvice` does not see exceptions thrown inside `DaoAuthenticationProvider` or other security filters. Form-login failures never reach `GlobalExceptionHandler`. US-02.3 owns the login failure handler. The global handler owns controller and unexpected MVC errors.

#### Message catalog

Put every user-visible string in `messages.properties`. Resolve it through Spring `MessageSource`. Do not hard-code login or error text in controllers, handlers, or templates.

| Key | Text | Used when |
|---|---|---|
| `auth.login.failed` | `Invalid username or password.` | Unknown user, bad password, locked account, disabled account |
| `auth.login.rate_limited` | `Too many login attempts. Try again later.` | Redis login rate limit or fail-closed Redis outage on `/login` |
| `auth.csrf.invalid` | `The request could not be completed.` | Missing or invalid CSRF token |
| `error.unauthorized` | `Authentication is required.` | Unauthenticated JSON request to a protected application route |
| `error.forbidden` | `Access is denied.` | Authenticated caller lacks permission |
| `error.not_found` | `The requested resource was not found.` | Unknown application route |
| `error.unexpected` | `An unexpected error occurred.` | Unhandled server error |

`auth.login.failed` is the only text US-02.3 may show for the four authentication failures. `auth.login.rate_limited` stays generic and does not say whether the IP or username counter tripped.

Internal exceptions may carry a stable key or a short diagnostic for logs. `JpaUserDetailsService` throws `UsernameNotFoundException` with message `User not found`. That text stays inside the provider path. The login page never renders it. Logs may include the username at debug level. Logs must not include the password or hash.

#### `GlobalExceptionHandler`

Declare `com.huylq.identityservice.web.GlobalExceptionHandler` as `@ControllerAdvice`.

It maps:

- validation and bad request → 400, catalog message, no field values that contain secrets
- unauthenticated MVC access that reaches the dispatcher → 401, `error.unauthorized`
- access denied that reaches the dispatcher → 403, `error.forbidden`
- missing application route → 404, `error.not_found`
- any other exception → 500, `error.unexpected`

JSON body for application errors:

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Authentication is required.",
  "instance": "/example"
}
```

`detail` always comes from the catalog. Do not copy `exception.getMessage()` into the response. Do not add account status, whether a username exists, or a stack trace.

The handler must ignore Authorization Server endpoints. Those responses stay under Spring Authorization Server. It must not convert `UsernameNotFoundException`, `BadCredentialsException`, `LockedException`, or `DisabledException` into distinct HTTP bodies.

CSRF rejection on `/login` uses `auth.csrf.invalid` and the same HTTP status for every CSRF failure. US-02.2 still requires CSRF to stay enabled.

Add `GlobalExceptionHandler` when the first application MVC error path exists, no later than US-02.2. US-02.1 only throws `UsernameNotFoundException` and does not render HTTP errors.

---

## 6. Phased implementation roadmap

Build in slices that you can run. Each milestone should end with a command or a browser path that either works or fails clearly.

### Milestone 1 — Skeleton, schema, form login

Fill Docker Compose. Set Identity Service port 9000. Add Flyway migrations for `users`, RBAC tables, and seed users. Implement `JpaUserDetailsService` with lock and disabled mapping. Configure the application `SecurityFilterChain` with form login. Add the message catalog and `web.GlobalExceptionHandler` with the application chain. Return `auth.login.failed` for every authentication failure. Leave Authorization Server endpoints for the next milestone, or enable them with in-memory users first if you want an early protocol smoke test.

**Done when:** a seeded user can log in, a locked user cannot, ten consecutive failures set `locked_until`, the session cookie is set, and you can read the Security filter TRACE log for that login.

### Milestone 2 — Authorization Server core

Add the three Spring JDBC tables. Seed `web-bff` and `orders-worker`. Persist an RSA key and publish JWKS. Enable Authorization Code + PKCE and Client Credentials. Set token TTLs. Require `state` and `S256`. Issue 5-minute JWT access tokens whose customizer sets `sub` and `aud=orders-api`.

**Done when:**

- a browser login through `/oauth2/authorize` returns a code
- an authorize request without `state` or without PKCE fails
- `POST /oauth2/token` with the verifier returns a JWT with `aud=orders-api`
- `orders-worker` can get a token with client credentials
- `GET /oauth2/jwks` returns the public key
- a token request without PKCE fails

### Milestone 3 — OIDC, RBAC claims

Turn on `.oidc()`. Require `nonce` on `openid` requests. Implement `OAuth2TokenCustomizer` so access tokens carry `scope`, `sub`, and `aud=orders-api`. Drop scopes the user cannot grant. Expose `/userinfo`. Add a consent page only if a client sets `requireAuthorizationConsent=true`. Seed `mobile-app` as a public PKCE client with no refresh token.

**Done when:** the ID token contains `sub` and `nonce`, `/userinfo` returns the profile for a valid access token, a user without `orders.write` cannot receive that scope, and `mobile-app` receives an access token and no refresh token.

### Milestone 4 — Rotation, reuse detection, logout

Set `reuseRefreshTokens(false)` on `web-bff`. Add refresh family tables and the `OAuth2AuthorizationService` decorator with a PostgreSQL transaction and row lock. Add `/oauth2/revoke`, logout that revokes the refresh family, and login plus token rate limiting. Write denylist keys if you want them ready for milestone 5. Leave public-client refresh and RP-initiated logout for later.

**Done when:**

- refresh returns a new refresh token
- replaying the previous refresh token revokes the family
- two concurrent refreshes of the same token produce one winner
- logout prevents refresh
- a still-unexpired access token remains valid until `exp` unless a denylist verifier is already running

### Milestone 5 — Gateway and resource server

Create a tiny Orders API that trusts `http://localhost:9000`, requires audience `orders-api`, and requires `SCOPE_orders.read`. Put Spring Cloud Gateway in front of it with the same JWT validation. Enable denylist checks on the gateway and Orders API, fail closed if Redis is down.

**Done when:** a valid user token can call Orders through the gateway, an expired token gets 401, a token missing the scope gets 403, a token with the wrong audience gets 401, a denylisted token gets 401 on Orders even if the gateway is bypassed, and a token signed by a retired key fails after that key leaves JWKS.

### Suggested token policy while you build

| Token | Format | Lifetime |
|---|---|---|
| Authorization code | opaque, one-time | 60 seconds |
| Access token | JWT RS256 | 5 minutes |
| ID token | JWT RS256 | 30 minutes unless `JwtGenerator` is customized |
| Refresh token | opaque, rotating, `web-bff` only | 8 hours absolute for local work |
| IdP session | server-side | 30 minutes idle |

Use an 8-hour refresh lifetime locally so you can test rotation without waiting a week. Production lifetimes can change later without changing the design.

### Deferred until the core flows work

- Public-client refresh tokens and a custom public-client refresh authentication provider
- Open registration
- Consent UI for first-party clients
- Redis authorization-code keys and Redis JWKS cache
- Spring Session Redis
- Automated key rotation and AES-GCM wrapping of the private JWK
- Single Logout
- MFA, DPoP, mTLS, device code, token exchange
- `/oauth2/introspect`
- Hashing tokens inside a replacement JDBC authorization service
- OpenAPI on the IdP

### What to read while coding

Read the filter TRACE log first. Then read `OAuth2AuthorizationCodeRequestAuthenticationProvider` and `OAuth2AuthorizationCodeAuthenticationProvider` with a debugger on a single PKCE login. After that, the JDBC row in `oauth2_authorization` will make more sense than any diagram.

When a tutorial disagrees with this RFC, trust the Spring Security 7 reference and the classes on your compile classpath. The project already depends on `spring-boot-starter-security-oauth2-authorization-server`, which is the correct Boot 4 starter.

Milestone 1 is the right place to start: Compose, port 9000, Flyway, seeded users, and one successful form login with the filter log open.
