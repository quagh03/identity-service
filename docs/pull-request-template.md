## Summary

<!-- What changed, and why. One or two sentences. -->

## Story

- Story:
- Feature:
- Milestone:
- RFC / ADR:
- Spike decisions:

## Scope

- [ ] This pull request implements one story, or one tightly related docs change
- [ ] Deferred SPIKE-18 work is not included
- [ ] Unrelated refactors are not included

## Protocol and security

<!-- Delete rows that do not apply. -->

- [ ] PKCE `S256`, `state`, and `nonce` rules still hold
- [ ] Redirect URI matching is unchanged, or the change is covered by tests
- [ ] Token `sub`, `aud`, TTLs, and granted `scope` match the story
- [ ] Login errors stay generic
- [ ] Rate limits and fail-closed Redis behavior match the story
- [ ] CSRF, session fixation, and cookie flags still hold
- [ ] Logs contain no tokens, codes, verifiers, passwords, or secrets

## Test plan

- [ ] `./gradlew test`
- [ ] GitHub Actions CI is green
- [ ] Story minimum test added or updated
- [ ] Fail-closed or negative path covered when the story requires it

Manual proof:

```text
# command or browser path that shows the story result
```

## Docs

- [ ] Story, RFC, or spike docs updated if behavior or fixtures changed
- [ ] Commit messages follow [commit conventions](commit-conventions.md)
- [ ] No local secrets added outside documented Flyway comments

## Notes

<!-- Residual risk, follow-up story, or a trade-off the reviewer should see. -->
