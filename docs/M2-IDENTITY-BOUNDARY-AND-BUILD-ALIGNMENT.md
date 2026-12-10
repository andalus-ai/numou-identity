# M2 — Identity ownership and build alignment

**Status:** boundary and build-contract hardening in progress  
**Baseline:** `main` at the implementation snapshot inspected for this milestone  
**Non-goal:** this milestone does not claim that the implementation is independently buildable or production-ready.

## 1. Canonical ownership contract

Identity owns the canonical subject record and stable subject identifier. A subject may represent a person or a legal organization. Identity lifecycle is distinct from the lifecycle of a customer's account, an employee's engagement, a supplier relationship, a merchant listing, or a driver's operational status.

Identity may own:
- Stable, non-reassignable subject identifiers and subject type.
- Canonical person and legal-organization identity records.
- Identity-owned names, verified contact-point references, addresses, and external identity links, with explicit provenance and lifecycle.
- Identity lifecycle commands, events, and read contracts.
- A stable subject-reference contract consumed by Security, Core Tenancy, and business capabilities.

Identity must not own:
- Password hashing/verification, credential enrollment/recovery, MFA, sessions, token issuance/validation, federation security, authorization policy/RBAC/ABAC, or security audit. These belong to `numou-security`.
- Tenant lifecycle, tenant membership/invitations, tenant discovery/provisioning, or tenant isolation context. These belong to Core/Tenancy in `numu`.
- Customer, workforce, supplier, merchant, driver, or other business relationship lifecycle. Those capabilities reference the canonical subject.
- Shared platform primitives already owned by Foundation.

A subject reference is an identifier, not proof of authentication, membership, or permission. Membership does not implicitly grant an application role. Authorization decisions must be made by Security using verified actor and tenant context plus resource/action/policy context.

## 2. Findings against the current snapshot

The current repository contains real domain/application/adapter code, but the snapshot still includes concerns that conflict with the ownership contract:

| Current area | Finding | Required destination/action |
|---|---|---|
| `User.passwordHash`, `PasswordHash`, `PasswordHasher`, `JBcryptPasswordHasher` | Credential lifecycle is mixed into canonical user identity | Move credential operations to Security; Identity retains only a stable subject reference |
| `TenantMembership`, membership ports/entities/resources | Tenant membership lifecycle is implemented in Identity | Move ownership to Core/Tenancy; preserve subject reference |
| `Role`, `Permission`, role assignment, effective permission and policy evaluation | Authorization model is implemented in Identity | Move to Security; avoid Identity-owned authorization tables |
| `identity_permissions`, `tenant_roles`, `authorization_policies`, security audit schema | Migration combines Identity, Tenancy and Security persistence | Reconcile migration history and ownership before any schema move; never rewrite applied migrations |
| `numou-security-spi` dependency in adapter | Direct Security coupling is present | Replace implementation-level dependency with a minimal stable subject contract or supported public API |
| Organization identity | Intended in README/inventory but not represented by a clear organization aggregate in the current three-module snapshot | Add only after person/organization subject model and identifier semantics are agreed |

This table is an architectural disposition, not an instruction to delete classes or drop tables immediately. Preserve existing data, migration checksums, event compatibility, and consumer behavior through an explicit staged migration.

## 3. Cross-capability contract

The minimum contract should be intentionally small:

- `SubjectId`: stable opaque identifier; never reuse an identifier for a different subject.
- `SubjectType`: person or organization, extensible without changing existing meanings.
- `SubjectReference`: identifier plus type; no credential, membership, role, or authorization state.
- Identity lifecycle events: versioned event name/schema, event ID, subject ID/type, occurred-at timestamp, and correlation/causation metadata.
- Read API: resolve a subject reference and retrieve only fields permitted by the caller's contract and privacy policy.

Do not expose JPA/Hibernate entities, repositories, database tables, password hashes, tenant membership records, or authorization policy objects as cross-capability contracts. For in-process composition use a public application port; for remote deployments use a versioned API/event schema. Avoid cyclic dependencies.

## 4. Build alignment

The root reactor now follows the shared platform convention:
- Parent: `tech.kayys.numou:numou-parent:0.1.0-SNAPSHOT`.
- Shared BOM: `tech.kayys.numou:numou-bom:0.1.0-SNAPSHOT`.
- Core package source: `https://maven.pkg.github.com/andalus-ai/numu`.
- Capability publication target remains `https://maven.pkg.github.com/andalus-ai/numou-identity`.

The parent is declared with an empty `relativePath`; no sibling checkout or monorepo-relative parent is assumed. Maven must be configured with an active repository profile and environment-backed GitHub Packages credentials before the parent can be resolved. See the build guidance in [Numou Security](https://github.com/andalus-ai/numou-security).

**Not yet verified:** clean-room resolution of parent/BOM/Foundation artifacts, the Quarkus adapter dependency graph, the external Security contract, and `mvn -B -ntp verify`. Do not report the reactor as build-green until those checks run in CI with read access to required packages.

## 5. Acceptance gates

- [ ] Produce a source-to-target manifest for every source path, including blob SHA, disposition, target path, and rationale.
- [ ] Agree and version the SubjectId/SubjectType/SubjectReference contract with Security and Core.
- [ ] Move credential/authentication/authorization ownership to Security without breaking authentication compatibility.
- [ ] Move tenant membership and tenant lifecycle ownership to Core/Tenancy.
- [ ] Reconcile database migrations and data ownership without editing already-applied migration history.
- [ ] Add contract tests proving Identity has no dependency on Security implementation or Core Tenancy implementation.
- [ ] Add person and organization identity tests, including identifier immutability and external-link uniqueness.
- [ ] Verify idempotent lifecycle commands and durable, transactionally consistent event publication.
- [ ] Run clean-room Maven verify and PostgreSQL migration/integration tests.
- [ ] Publish artifacts and migrate consumers only after the above gates pass.

## 6. Next implementation milestone

M3 should implement the stable subject-reference contract and architecture tests first. It should not expand authentication, RBAC, ABAC, or tenant membership inside Identity. The larger mixed-source extraction must be performed as explicit compatibility-preserving migrations coordinated with `numou-security` and Core/Tenancy.
