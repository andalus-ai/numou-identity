# Agent Instructions — Numou Identity

## Mission and ownership
- This repository owns canonical identity subjects (people and organizations), identity-owned profile data, contact points, postal addresses, and external identity references.
- Keep Identity reusable across Numou products. Do not add CRM/customer, workforce/employee, supplier, merchant, driver, or other business lifecycle fields to canonical identity aggregates. Those capabilities reference `SubjectReference`.
- Numou Security owns credentials, authentication, MFA, verification challenges/proofs, sessions, federation security, authorization, and security audit.
- Numou Core/Tenancy owns tenant lifecycle, tenant membership, tenant context, and tenant isolation.
- A `SubjectId`, `UserId`, contact point, or external identity link is not proof of authentication, membership, role, or authorization.

## Architecture rules
- Keep `numou-identity-domain` framework-free and persistence-free. Domain code must not depend on Quarkus, Spring, JPA/Hibernate, HTTP, messaging clients, Security internals, or Tenancy internals.
- Application code orchestrates use cases through ports. Adapters implement ports; do not leak adapter or persistence types into domain/public contracts. PersonProfile and OrganizationProfile access must go through their aggregate-specific repository ports and ProfileApplicationService; every operation requires an explicit tenant context and Security authorization check. Repository updates must atomically compare the expected revision.
- Identity application may depend on published, stable Security SPI contracts for credential use cases; it must not depend on Security adapter implementations.
- Depend on shared Numou Foundation abstractions rather than introducing duplicate IDs, Money, clocks, event envelopes, or common primitives.
- Preserve the separate `Person`, `Organization`, and legacy `User` models until an explicit, tested migration maps them. Do not silently equate a User with a Person.
- Keep contracts additive and versionable. Avoid breaking public constructors, serialized enum codes, event names, or identifiers without a migration plan.

## Identity data and privacy
- Store the minimum canonical identity data required by a use case. Never put passwords, hashes, access/refresh tokens, OAuth secrets, verification codes, or challenge material in Identity profile objects or user aggregates.
- Email/phone normalization is not deliverability, ownership, or verification. Only a trusted Security verification workflow may establish verification; domain state must not self-assert proof.
- External identity links contain provider keys and opaque external subject identifiers only. Never persist provider credentials or tokens here.
- Do not assume every country requires a postal code or has the same address structure. Keep country-specific validation in jurisdiction-aware adapters.
- Avoid logging contact values, addresses, external identifiers, or other personal data. Tests and fixtures must use synthetic data.
- Changes to personal data should have explicit lifecycle/provenance and retention considerations. Do not invent consent or legal-basis claims.

## Profile extensions
- Support multiple contacts and addresses; purpose/label/primary metadata is descriptive profile data, not authorization.
- Custom attributes must be typed, versioned, capability-namespaced, and bounded. Do not add arbitrary JSON blobs or use Identity as a generic business-data store.
- The capability that owns an attribute namespace defines its schema, validation, access policy, migration, indexing, and retention.
- Never place credentials, tokens, verification challenges, secrets, or high-risk data in profile attributes.

## Shared profile implementation
- PersonProfile and OrganizationProfile must delegate common contact, address, external-link, and attribute invariants to the package-private ProfileDetails component.
- Keep subject-specific identity and lifecycle in the owning aggregate; ProfileDetails is an aggregate-owned component, not a standalone aggregate or persistence repository.
- Add shared invariant tests whenever profile behavior changes; avoid duplicating invariant implementations in the two aggregate roots.

## Canonical subjects and Security principals
- Identity owns canonical Person/Organization subjects and the typed `SubjectReference` contract. Security owns principals, authenticators, sessions, authentication lifecycle, and the principal-to-subject binding.
- Never equate legacy `UserId`/ `identity_users.id` with canonical `SubjectId` by UUID, email, phone, or name. The legacy User model remains a compatibility/migration source until all consumers are explicitly migrated.
- A Person/Organization may exist without a Security principal. A principal may be unlinked or machine/service-oriented. Binding/rebinding requires an explicit Security-owned workflow, evidence/provenance, audit and lifecycle policy.
- Other capabilities reference canonical subjects and own their own customer/worker/supplier/merchant/driver/representative relationships. Do not add those roles to Identity aggregates.
- Do not create a principal table or principal-binding aggregate in Identity, and do not make Identity domain depend on Security domain. Reuse the existing `SubjectReference` contract across capability boundaries.
- Do not backfill or destructively migrate legacy users until Security principal ownership, Core/Tenancy membership actor identifiers, cardinality, proof/rebind policy and downstream references have been reviewed together.
- Resolve the mismatch between the legacy V1 `identity_users.password_hash` column and the current `UserEntity`/repository model with Security before changing or dropping the column.

## Persistence ownership and migration gate
- Treat the existing V1 migration as legacy schema, not as proof that every table belongs to Identity. The `identity_users` table/repository is a legacy account model; never equate its ID with canonical `Person.SubjectId`.
- Core/Tenancy owns tenant lifecycle and membership. Security owns credentials, principals, roles, permissions, authorization policies, service accounts and security audit. Identity owns canonical Person/Organization subjects and their profile data. Event/outbox ownership follows the producing capability and shared platform contracts.
- Do not add profile persistence until subject-to-principal linkage, profile visibility (global canonical subject vs tenant-specific data), contact uniqueness, attribute namespace governance, transaction model, retention and migration source are explicitly decided and documented.
- Profile repository ports are internal application ports. All inbound access must pass through ProfileApplicationService authorization; do not expose an unauthenticated alternate repository path. API adapters must map validated DTOs to explicit commands rather than trust serialized domain aggregates.
- The adapter currently includes both reactive PostgreSQL/Hibernate Reactive and JDBC PostgreSQL/Flyway. Do not mix transaction models for a single profile aggregate write; document the selected model and verify it with PostgreSQL integration tests.

## Domain implementation
- Validate invariants at value-object/aggregate boundaries; do not perform cross-aggregate uniqueness checks inside a single aggregate.
- Repository/application services enforce cross-subject uniqueness transactionally, with database constraints and race-safe handling where required.
- Use injected/explicit `Instant` values for domain transitions; avoid system-clock reads in domain code.
- Reconstitution must not emit new domain events. No-op updates should not emit events.
- Prefer immutable value objects and defensive copies of collections.
- Do not add persistence migrations until the existing schema and source-to-target migration inventory have been reconciled.

## Credential integration
- Security is the only owner of password hashing, verification algorithms and credential persistence. Do not reintroduce Identity-owned PasswordHash, PasswordHasher, BCrypt, or password columns.
- Identity may orchestrate `PasswordCredentialPort` and `PasswordCredentialStorePort` through the published Security SPI only.
- Preserve the canonical Identity UUID as `CredentialSubjectId`; do not create a second user/subject identity in Security.
- Hashing is CPU-bound. Run Security password KDF calls on a bounded worker execution path, never a reactive event loop. Clear temporary mutable password arrays in a finally block.
- User and credential creation must share the same reactive UnitOfWork/session transaction. Do not publish a registration event or commit one row if the other write fails.
- Run Security's credential schema migration V202 before Identity V203. V203 must validate every copied hash before dropping the legacy Identity column. Never force password resets or silently overwrite an existing Security credential.
- Identity currently has no local password-login use case. Do not invent one as part of registration cutover; any future login flow must call Security verification and version-fenced rehash contracts.

## Quarkus runtime baseline
- Quarkus is confined to `numou-identity-adapter`; the current platform baseline is Quarkus 4.0.2 and Java 21.
- Use the Quarkus 4 REST extensions (`quarkus-rest`, `quarkus-rest-jackson`); do not reintroduce the `quarkus-resteasy-reactive*` artifact coordinates.
- Let the Quarkus BOM manage extension versions. Review Jackson 3, Vert.x 5, Hibernate Reactive/Panache and REST migration impacts before adding direct integrations.
- Domain and application modules must remain framework-free.

## Tests and verification
- Add unit tests for normalization, invalid input, duplicate handling, lifecycle transitions, event behavior, and reconstitution.
- Add ArchUnit coverage for domain dependency boundaries when architecture changes.
- Run the narrowest relevant tests, then `mvn -B -ntp verify` when repository credentials and shared parent/BOM/Foundation/Security artifacts are available.
- Report exactly which commands ran and their outcomes. Never claim tests, builds, CI, package publication, or migration validation passed unless observed.
- Do not weaken or skip existing tests merely to make a build green.

## Repository workflow
- Read the relevant module POM, existing domain types, tests, and docs before editing.
- Update docs when changing capability boundaries, public contracts, or migration requirements.
- Keep one coherent milestone per pull request. Prefer additive changes and small, reviewable commits.
- Do not commit secrets, local configuration, generated build output, or personal data.

## Continuous integration verification gate
- The required repository CI workflow is `.github/workflows/ci.yml`; it must build the complete Maven reactor on Java 21 with `mvn -B -ntp verify`.
- CI may use the workflow-provided `GITHUB_TOKEN` for read-only GitHub Packages access; never commit credentials or weaken tests to bypass package/build failures.
- A green Maven reactor does not replace PostgreSQL/Flyway, Kafka/outbox, OIDC, or deployment integration verification. Document these separately and add them only with reproducible test infrastructure. The CI job preserves Surefire/Failsafe reports even when verification fails; inspect those reports rather than treating a workflow trigger as a pass.


## M14 Security integration audit
- Security's current `Principal`/`PrincipalId` and `AuthenticationResult` do not carry Identity's canonical `SubjectReference`; do not treat a deterministic principal UUID derived from OIDC `sub` as a canonical Person/Organization `SubjectId`.
- The current Security SPI has no principal-to-subject binding or resolution contract. `CredentialSubjectId` is a credential-store key and must not be assumed equal to `PrincipalId` or to a typed subject reference.
- Security's social-graph `IdentitySubjectRef` is an issuer/subject external federation reference, not Identity's canonical `SubjectReference` and not a principal binding.
- Security's current `AGENTS.md` ownership statement conflicts with M13 and its own principal implementation; correct it in the Security repository before implementing cross-capability binding.
- Keep binding ownership in Security and the canonical Person/Organization subject contract in Identity. Define a versioned, typed, dependency-cycle-free contract before adding persistence or API behavior.
- Do not infer identity or membership from matching UUIDs, JWT subject strings, email, username, or contact values. Core/Tenancy remains authoritative for tenant lifecycle and membership.
- See `docs/M14-SECURITY-PRINCIPAL-SPI-AUDIT.md` for inspected contracts, findings, and implementation gates.


## M15 Canonical subject contract design
- Keep canonical Person/Organization subject identity in Identity and principal/binding lifecycle in Security; Core/Tenancy owns tenant membership.
- Treat `PrincipalId`, `CredentialSubjectId`, `SubjectId`, legacy `UserId`, OIDC issuer/subject and membership actor IDs as distinct until an explicit audited mapping exists.
- A principal-to-subject binding is not tenant membership, role assignment, representative authority, or an authorization decision.
- Prefer a small Identity-owned, versioned contract artifact for the typed canonical subject reference if no existing artifact fits; do not expose Identity aggregates or introduce Security-domain ↔ Identity-domain dependency cycles.
- Do not place Identity semantics in a generic Foundation catch-all. Verify Maven dependency and release topology before creating/publishing a contract artifact.
- Security should own binding aggregate, lifecycle, persistence, audit and outbox. Do not add binding storage to Identity.
- Do not add a subject reference directly to Security Principal until approved cardinality/lifecycle prove it is an intrinsic single-valued property; a separate binding aggregate and context projection are safer defaults.
- Core/Tenancy must confirm its membership actor identifier before any legacy User/principal migration.
- See `docs/M15-CANONICAL-SUBJECT-CONTRACT-DESIGN.md` for the proposed contract, dependency direction, open owner decisions and test gates.


## M16 Core/Tenancy membership actor audit
- Core/Tenancy currently uses Foundation `UserRef(UUID)` as the tenant membership subject. Its UUID payload is not proof of equivalence to Identity `SubjectId`, Security `PrincipalId`, legacy `UserId`, or OIDC issuer/subject.
- Keep the membership subject distinct from the actor who performs membership lifecycle operations.
- The inspected invite command carries an untyped actor string and stores it in `AuditMeta`; accept/remove commands carry actor strings that their current use cases do not consume. The inspected membership events identify the member but not the actor.
- Foundation `ActorId` is a generic string wrapper and is not itself a verified Security principal context. Do not treat it as one without a typed, trusted boundary contract.
- Do not map or backfill UserRef/UserId/ActorId to SubjectId/PrincipalId by UUID, email, phone, username, display name, or OIDC `sub`.
- Before changing membership contracts, obtain Core/Tenancy ownership decisions for what UserRef identifies and whether membership is account/principal-based or canonical-subject-based; obtain Security's verified actor-context contract.
- Membership commands/events/audit must represent member and actor separately, and consistently record the actor for every state-changing operation.
- See `docs/M16-CORE-TENANCY-MEMBERSHIP-ACTOR-AUDIT.md` for source evidence, open owner decisions, migration gates and verification limits.


## M17 Membership subject and trusted actor contract
- Keep tenant membership subject distinct from the actor who performs a membership operation.
- Proposed target for owner review: human membership references a canonical Identity Person subject; service membership references an explicitly typed Security service principal. Do not treat Organization as a human member by default.
- Security's current `CurrentPrincipalContextPort` exposes a verified Principal and tenant for request execution, but Principal has no explicit actor-kind contract and the request context is not a complete background/service execution identity.
- Never use principal handle, Foundation `ActorId.system()/anonymous()`, raw command actor strings, message headers, or job payloads as proof of a trusted actor.
- Core/Tenancy owns membership lifecycle and must persist the member subject and acting actor independently. Security owns principal kind and verified actor context; Identity owns canonical Person/Organization subjects.
- Do not convert existing `UserRef` UUIDs to SubjectId or PrincipalId without an approved, evidence-backed migration.
- See `docs/M17-MEMBERSHIP-SUBJECT-ACTOR-CONTRACT-DESIGN.md` for the proposed model, dependency direction, audit requirements, compatibility plan and owner decisions.


## Canonical subject contract artifact
- `numou-identity-contract` is the small, framework-free cross-capability reference artifact; keep it limited to stable canonical subject references and wire compatibility.
- `CanonicalSubjectReference` carries an opaque Identity-owned subject UUID and a stable lower-case type code (`person` or `organization`). Contract/schema versions belong in the enclosing API/event envelope.
- Keep `SubjectReference` as the Identity domain value object and map explicitly at the boundary; do not expose aggregates, profiles, repositories, or application services through the contract artifact.
- Do not add Foundation, Security, Tenancy, Quarkus, persistence, or business-capability runtime dependencies to the contract artifact.
- Security may consume the published contract from its SPI only after the artifact is released; Security owns principal-to-subject binding storage and lifecycle.
- A subject reference is not proof of authentication, membership, representative authority, role, or authorization. Never infer a mapping from UUID equality or contact/federation attributes.
- Unknown subject type codes must fail closed. Adding subject kinds requires explicit compatibility review and a contract release.
- See `docs/CANONICAL-SUBJECT-REFERENCE-CONTRACT.md`.
