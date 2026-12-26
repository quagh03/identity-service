# F-02 — Session and authentication

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

Form login, generic failure errors, Redis rate limits, durable failed-login counters, and temporary lockout.

- **Depends on:** [F-01](../f-01-platform-and-storage/README.md)
- **RFC milestone:** 1

## Stories

| ID | Story | File |
|---|---|---|
| US-02.1 | Load users and map account status in `JpaUserDetailsService` | [us-02.1-load-users-and-map-account-status-in-jpauserdetailsservice.md](us-02.1-load-users-and-map-account-status-in-jpauserdetailsservice.md) |
| US-02.2 | Serve form login on the application filter chain | [us-02.2-serve-form-login-on-the-application-filter-chain.md](us-02.2-serve-form-login-on-the-application-filter-chain.md) |
| US-02.3 | Return one generic login error for every authentication failure | [us-02.3-return-one-generic-login-error-for-every-authentication-failure.md](us-02.3-return-one-generic-login-error-for-every-authentication-failure.md) |
| US-02.4 | Rate-limit failed logins in Redis and fail closed | [us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md](us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md) |
| US-02.5 | Increment `failed_logins` after login already works | [us-02.5-increment-failed-logins-after-login-already-works.md](us-02.5-increment-failed-logins-after-login-already-works.md) |
| US-02.6 | Temporarily lock an account after repeated failures | [us-02.6-temporarily-lock-an-account-after-repeated-failures.md](us-02.6-temporarily-lock-an-account-after-repeated-failures.md) |
