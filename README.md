# identity-service

OAuth 2.1 / OIDC Identity Provider for local microservice work.

- Documentation index: [docs/README.md](docs/README.md)
- Design RFC: [docs/architecture/system-design.md](docs/architecture/system-design.md)
- Architecture and ADR log: [docs/architecture/architecture-viewer.html](docs/architecture/architecture-viewer.html)
- Implementation backlog: [docs/backlog/README.md](docs/backlog/README.md)
- Coding conventions: [docs/coding-conventions.md](docs/coding-conventions.md)
- Commit conventions: [docs/commit-conventions.md](docs/commit-conventions.md)
- Pull request template: [docs/pull-request-template.md](docs/pull-request-template.md)

The Identity Service listens on port 9000. Issuer for local work: `http://localhost:9000`.

## CI

GitHub Actions runs on every pull request commit, on pushes to `develop`, and on manual dispatch. The workflow assembles the jar, runs `./gradlew test`, and uploads the test report. Later stories that use Testcontainers need Docker; GitHub-hosted Ubuntu runners already provide it.
