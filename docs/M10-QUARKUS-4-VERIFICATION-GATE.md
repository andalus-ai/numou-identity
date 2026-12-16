# M10 — Quarkus 4 verification gate

## Scope

M9 merged the Quarkus platform BOM and Maven plugin at 4.0.2, selected Java 21, and replaced the old RESTEasy Reactive artifact coordinates. M10 makes CI output more diagnostic and records what is and is not verified. It does not claim that changing the BOM alone proves runtime compatibility.

## Repository inspection

The adapter currently declares these Quarkus integrations:

- REST and Jackson REST serialization
- Hibernate Reactive Panache and the reactive PostgreSQL client
- JDBC PostgreSQL and Flyway
- SmallRye Kafka messaging
- Arc/CDI and OIDC
- Quarkus JUnit 5

The runtime configuration selects both reactive and JDBC PostgreSQL URLs, Flyway-at-start and Hibernate schema validation. This is a deliberate dual-client arrangement only if the deployed runtime and migration lifecycle are configured consistently; it must be exercised against a real PostgreSQL service before release.

The existing V1 migration creates identity users, tenant/membership and RBAC tables, service-account tables, an identity outbox and security audit. That migration is not proof that those tables have correct capability ownership. In particular, tenant lifecycle and membership ownership must be reconciled with Core/Tenancy before profile persistence or schema expansion. M10 does not change or bless that schema.

A source-level search for legacy javax persistence, JAX-RS and injection imports and direct Jackson/Vert.x/Hibernate APIs did not return indexed matches. GitHub code search is not a substitute for compilation and the search index may be incomplete.

## CI changes

The Java 21 Maven reactor workflow now:
- Prints the Java and Maven toolchain versions for diagnosis.
- Runs the full reactor with mvn -B -ntp verify.
- Uploads Surefire and Failsafe reports even when the build fails, when reports exist.
- Keeps GitHub Packages credentials in the workflow environment only; no credentials are stored in the repository.

## Required verification and release gate

A merge is not a Quarkus 4 compatibility sign-off until all of these have evidence:

1. Pull-request CI completes successfully on Java 21 and the full Maven reactor.
2. Adapter packaging starts successfully in JVM mode.
3. A disposable PostgreSQL instance accepts the migration from an empty schema and Hibernate validation succeeds afterward.
4. Migration rerun/upgrade behavior is tested; constraints and triggers are exercised, not merely parsed.
5. Kafka publishing/outbox behavior is tested for retry, duplicate delivery and failure recovery.
6. OIDC startup and protected/public route behavior are tested with a test issuer.
7. No secrets or personal data appear in logs or test fixtures.

Items 2–6 require reproducible integration infrastructure and are not represented as passing in this milestone.

## M10 outcome

This change improves CI observability and makes the remaining verification gate explicit. No Maven command was executed by the authoring environment. The workflow run attached to this pull request is the authoritative build result; until it completes successfully, Quarkus 4 compatibility remains unverified.
