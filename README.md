# Numou Identity

Identity is the canonical identity capability for the Numou platform.

**Implementation status:** the initial three-module implementation is being aligned with the Security and Core capability boundaries. M2.4 moves password credential ownership to Numou Security; independent release acceptance still requires source-to-target reconciliation, a clean Maven build, PostgreSQL/Flyway migration verification and consumer contract checks.

## Capability ownership

Identity owns canonical subject identity and lifecycle, including stable subject references and identity-owned profile/contact/address and external-identity-link records.

Identity does **not** own:
- Authentication, credential hashing/verification and lifecycle, MFA, sessions, federation security, authorization policy evaluation, or security audit. These belong to **Numou Security**.
- Tenant lifecycle, tenant membership, provisioning, tenant discovery, or tenant-isolation context. These belong to **Numou Core / Tenancy**.
- Customer, employee/worker, supplier, merchant, or driver lifecycle. Those belong to their respective business capabilities and reference canonical Identity subjects.

A user/principal identifier is not proof of authentication, tenant membership, or authorization. Membership is not an implicit role grant. Cross-capability calls use published SPI contracts; consumers must not depend on Identity persistence entities or tables.

See [the M1 extraction inventory](docs/M1-IDENTITY-EXTRACTION-INVENTORY.md) and the [ownership and build alignment milestone](docs/M2-IDENTITY-BOUNDARY-AND-BUILD-ALIGNMENT.md) for the broader extraction context.

## Current modules

| Module | Responsibility |
|---|---|
| `numou-identity-domain` | Canonical identity subject and lifecycle invariants; no credentials |
| `numou-identity-application` | Identity use cases and application ports; orchestrates Security credential SPI |
| `numou-identity-adapter` | Runtime, Identity persistence, messaging and Security integration |

The implementation still contains mixed Security and Core Tenancy legacy areas beyond this password cutover. Their presence is a migration finding, not a declaration that those concerns are Identity-owned. Do not expand those areas or add dependencies on their internal implementations.

## Credential ownership and migration

Security owns password hashing policy, verification algorithms and persistence in `security_password_credentials`. Identity keeps the canonical user UUID and no longer stores password hashes in its aggregate or `identity_users` row.

The adapter consumes Security SPI, Argon2id/legacy BCrypt adapters and the Security PostgreSQL credential adapter. Registration computes the new hash on a worker thread, then persists the Identity user and Security credential through the same Hibernate Reactive UnitOfWork/session. The credential subject UUID is exactly the Identity user UUID.

The Flyway locations include Security's `db/migration/security-credentials` migration (V202) and Identity's V203 cutover. V203 copies every existing hash without re-hashing, validates that each Security row matches its source, and only then drops `identity_users.password_hash`. A mismatch aborts the migration. Treat this migration as forward-only: take a verified database backup and use a restore/forward-fix procedure rather than attempting to re-add the old column manually.

See [M2.4 Security credential cutover](docs/M2.4-SECURITY-CREDENTIAL-CUTOVER.md).

## Build and packaging

The reactor inherits the neutral `tech.kayys.numou:numou-parent` and imports the shared `tech.kayys.numou:numou-bom`. Both are resolved from the Core GitHub Packages repository.

Configure Maven credentials and an active repository profile as described in the [Numou Security build guide](https://github.com/andalus-ai/numou-security); never commit credentials. Security SPI, hashing and PostgreSQL credential adapter artifacts must be published at a compatible version before the consumer build can resolve them.

The intended verification command is:

```bash
mvn -B -ntp verify
```

A successful local or clean-room build has not yet been verified for this repository. Do not treat a configured command or source compilation as evidence that the parent, BOM, Foundation/Security artifacts, PostgreSQL/Flyway, Kafka/outbox, OIDC or deployment integration has been verified.

## Migration acceptance

Before release:
1. Reconcile transferred source paths and preserve stable subject identifiers.
2. Keep authentication/credential ownership in Security and tenancy in Core/Tenancy.
3. Verify V202/V203 ordering, backfill equality, transactional registration and failure rollback.
4. Run domain/application tests and a PostgreSQL migration integration test.
5. Verify a clean independent consumer build against published Security artifacts.
6. Publish Identity artifacts only after the independent build and consumer checks pass.

The source monorepo remains the compatibility reference until these gates pass.
