# M10 — Quarkus 4 CI Verification Gate

## Objective

Make the Quarkus 4.0.2 / Java 21 baseline continuously buildable before adding new profile application contracts or persistence. This milestone adds a reproducible CI entry point; it does not presume compatibility merely because the BOM version was changed.

## CI contract

The `.github/workflows/ci.yml` workflow runs for pull requests targeting `main`, pushes to `main`, and manual dispatch.

- Uses Temurin Java 21.
- Configures Maven dependency caching.
- Grants read-only repository and GitHub Packages permissions.
- Configures Maven server id `github` to use the workflow actor and `GITHUB_TOKEN`, matching the repository id used for the shared Numou parent/BOM and Foundation artifacts.
- Runs the complete multi-module reactor with `mvn -B -ntp verify`; it must not silently skip tests or modules.

If package downloads fail with authorization errors, verify that the relevant GitHub Packages permissions allow this repository to read the required packages. Do not commit credentials or replace private dependencies with local stubs to make CI pass.

## What a green reactor build establishes

A successful run is evidence that the configured JDK can resolve dependencies, compile the reactor, execute its configured tests, and complete Maven verification for the current source tree.

It does **not** by itself establish:
- PostgreSQL connectivity, schema correctness, Flyway migration safety, or reactive transaction behavior.
- Kafka broker connectivity, delivery guarantees, or outbox relay behavior.
- OIDC provider interoperability or production token-validation configuration.
- Runtime/native-image readiness, deployment configuration, or load behavior.
- Compatibility of code paths not exercised by the existing tests.

## Quarkus 4 follow-up verification

After the first CI run, inspect compiler and test failures rather than weakening checks. In particular, review Quarkus 4 / Java 21 compatibility at the adapter boundary for REST/Jackson, Hibernate Reactive/Panache, PostgreSQL clients, Flyway, OIDC, and SmallRye Kafka. Resolve actual incompatibilities in focused changes with regression tests.

Database-backed and broker-backed integration tests should be introduced only after the repository has an explicit, reproducible service/test-container strategy and a reconciled schema. Do not add speculative profile tables or migrations in this gate.

## Next milestone boundary

Only after the Java 21 reactor gate is green should profile use cases be introduced. The application layer should define profile repository and authorization/context ports; Core/Tenancy remains the source of tenant context and membership, Security remains the source of authorization decisions, and Identity remains the source of canonical person/organization profile data. A subject identifier alone never grants access.
