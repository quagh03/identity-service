# Commit conventions

Commit messages follow the existing history (`docs:`, `deps:`) and Conventional Commits. One commit should be one logical change. A story may be one commit or a small series, as long as each commit stays reviewable.

## Format

```text
<type>(<scope>): <summary>

<body>

Story: US-01.2
Spike: SPIKE-02
```

- `type` is required.
- `scope` is optional. Use a story id, feature id, or area name.
- `summary` is required.
- `body` is optional for tiny docs or dependency commits. Use it when the reason is not obvious from the summary.
- `Story:` and `Spike:` trailers are required when the commit implements a backlog story or a spike decision.

## Types

| Type | Use when |
|---|---|
| `feat` | A story adds behavior, schema, or protocol support |
| `fix` | A bug or failed acceptance criterion is corrected |
| `test` | Tests change and production code does not |
| `docs` | RFC, backlog, conventions, or README text changes |
| `deps` | Gradle or wrapper dependencies change |
| `refactor` | Structure changes and behavior stays the same |
| `chore` | Tooling, Compose, ignore rules, or local developer setup |
| `security` | A security control changes outside a named feature story |

Use `feat` for a story that also adds tests. Use `test` only when the commit is tests alone.

## Scope

Prefer the backlog id:

```text
feat(us-01.2): seed IAM accounts with Flyway
feat(f-02): add form login and generic failure errors
fix(us-02.4): fail closed when Redis is down
docs(spikes): record lockout and seed fixtures
chore(compose): run PostgreSQL 16 and Redis 7
```

Use a short area name only when no story or feature id fits: `config`, `flyway`, `redis`, `ci`.

## Summary

- Write in the imperative mood: `seed`, `add`, `reject`, not `seeded` or `adds`.
- Start with a lowercase verb after the colon.
- Keep the subject at 72 characters or fewer.
- Do not end the subject with a period.
- Name the behavior, not the files: `require S256 PKCE on authorize`, not `update SecurityConfig`.

## Body

Wrap the body at 72 characters. Explain why the change exists. Mention the acceptance criterion or spike when that is the reason.

```text
feat(us-02.4): rate-limit failed logins in Redis

Count failures per IP and per username. Reject the 11th failure
inside 15 minutes, and fail closed if Redis is down.

Story: US-02.4
Spike: SPIKE-06
```

## Trailers

| Trailer | When |
|---|---|
| `Story: US-xx.y` | The commit implements or fixes that story |
| `Spike: SPIKE-nn` | The commit depends on a recorded spike decision |
| `Refs: #12` | The commit relates to a GitHub issue or pull request |

Put trailers after a blank line at the end of the message.

## What not to commit

Do not put secrets in the subject, body, or diff:

- passwords, password hashes, or client secrets, except documented local-only Flyway comments
- tokens, authorization codes, or PKCE verifiers
- private JWKs or `IDENTITY_KEY_ENCRYPTION_SECRET`
- `.env` files

## Examples

```text
docs: add coding and commit conventions
```

```text
deps: add flyway-database-postgresql
```

```text
feat(us-01.1): run PostgreSQL and Redis from Compose

Add healthchecks, named volumes, and Redis noeviction so later
stories have durable storage and expiring cache state.

Story: US-01.1
```

```text
feat(us-04.2): enforce S256 PKCE on authorize

Reject a missing code_challenge, plain, and a missing method.
Spring Security 7 already defaults requireProofKey to true.

Story: US-04.2
```

```text
fix(us-06.4): revoke the family when a consumed refresh is replayed

A consumed-hash hit must revoke the family. Returning the
authorization lets Spring answer invalid_grant and leave the
newer refresh token alive.

Story: US-06.4
```

## Branch and pull request

- Branch from `develop`.
- Keep one story, or one tightly related docs change, in one pull request.
- Squash only when the branch commits are noisy and the final message still follows this convention.
- Fill in the [pull request template](pull-request-template.md).
