# M9 — Quarkus 4 baseline and profile application boundary

## Runtime baseline

- Quarkus platform BOM and Maven plugin: **4.0.2**.
- Java compilation baseline: **21** (Quarkus 4 minimum).
- REST stack: `quarkus-rest` and `quarkus-rest-jackson`; the old `quarkus-resteasy-reactive*` artifacts are no longer used.
- The Quarkus BOM manages extension versions; do not pin individual Quarkus extensions independently.
- Quarkus dependencies remain confined to `numou-identity-adapter`. Domain and application modules remain framework-free.

Quarkus 4 changes include the Java 21 baseline, Vert.x 5, Jackson 3 and major Hibernate stack updates. Review direct use of Vert.x, Jackson APIs, Hibernate Reactive/Panache and REST serialization before considering this migration complete.

## Profile application-layer boundary

M8 consolidated PersonProfile and OrganizationProfile invariants in the domain. The application layer still contains legacy User, Security and Tenancy workflows and has no established profile repository contract. Do not route canonical profile commands through UserRepository or the legacy membership services.

The next profile application increment should introduce aggregate-specific ports and use cases:

- Person profile: load/create/update by canonical person SubjectId.
- Organization profile: load/create/update by canonical organization SubjectId.
- Authorization is checked through an explicit application port supplied by the owning Security integration; Identity domain code must not import Security.
- Tenant context and membership are supplied by Core/Tenancy. A SubjectId alone never establishes tenant access.
- Repository writes must support optimistic concurrency and transactionally persist aggregate state plus any durable event/outbox record.
- Cross-subject uniqueness (for example normalized contact values where policy requires it) must be enforced transactionally by the persistence adapter, not by ProfileDetails.

This PR establishes the runtime baseline and documents the boundary. It does not invent persistence mappings or migrations before the profile schema and legacy User/Security/Tenancy ownership are reconciled.

## Required migration verification

Run on JDK 21 with repository credentials and shared Numou artifacts available:

```bash
mvn -B -ntp -pl numou-identity-adapter -am verify
```

Then run the full reactor:

```bash
mvn -B -ntp verify
```

Check Quarkus 4 migration impacts in REST resources/serializers, Hibernate Reactive 5.1/Panache, PostgreSQL clients, Flyway, OIDC and SmallRye Kafka. Validate both JVM packaging and database startup/migration against a disposable PostgreSQL instance. No verification is claimed by this design note.
