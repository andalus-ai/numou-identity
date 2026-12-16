# M14 — Security Principal and Identity Subject Integration Audit

## Scope

Read-only audit of the current `andalus-ai/numou-security` main branch against the M13 Identity ownership decision. This milestone changes only Identity documentation. It does not modify Security, Core/Tenancy, schemas, APIs, or runtime behavior.

## Executive finding

M13's ownership boundary is directionally correct, but the implementation does not yet provide the principal-to-canonical-subject association it describes. Security has an authenticated `Principal` model and an opaque `CredentialSubjectId`, but the inspected public Security SPI contains no principal-to-subject binding/resolution port, and the current request authentication adapter does not resolve a principal to Identity's `SubjectReference`.

Do not implement the association in Identity or infer it from matching UUIDs, JWT subject strings, usernames, email addresses, or contact values.

## Security implementation observed

### Principal and authentication

- `security-domain/.../authorization/Principal.java` defines `Principal(PrincipalId id, String handle, Set<TenantId> tenantIds)`. It models an authenticated actor and carries tenant IDs, but no Identity subject reference.
- `PrincipalId` is a Security-owned UUID wrapper.
- `AuthenticationResult` returns a `Principal` and authenticated metadata.
- `AuthenticationPort` authenticates requests and returns an `AuthenticationResult`; it does not expose a canonical Identity subject association.
- `security-application/.../context/SecurityContext` carries the principal, selected tenant, roles and request metadata. It also has no subject reference.

### How the HTTP adapter creates a principal

`RequestSecurityFilter.principal()` currently:
1. Requires the validated token's `sub` claim.
2. Uses the configured UUID user-ID claim as `PrincipalId` when present.
3. Otherwise derives a deterministic UUID from the string `sub:<issuer-subject-value>`.
4. Builds the principal's tenant set from the configured tenant-membership claim.
5. Uses `preferred_username` (or the token subject) as the display/audit handle.

This is an authentication-adapter principal identifier strategy. It is not a lookup or verified binding to Identity's `SubjectId`. A deterministic UUID derived from an OIDC subject must not be treated as the canonical Person/Organization ID.

The filter then resolves request tenant context through `TenantGuard`. That is separate from principal-to-subject resolution and does not establish a Person or Organization association.

### Security SPI inventory

The inspected `security-spi` exposes:
- `AuthenticationPort`
- `AuthorizationServicePort`
- `PasswordCredentialPort`
- `PasswordCredentialStorePort`
- `PolicyPort` and `ResourceAuthorizationPort`
- `TenantMembershipResolver`, `TenantResolver` and tenant-resolution request contracts
- `AuditPort`

No inspected SPI type defines principal-to-Identity-subject binding, lookup, lifecycle, or rebind operations. There is no separate `numou-security-spi` repository in the current organization search; the SPI is a module inside `numou-security`.

### Credential subject is not principal binding

`CredentialSubjectId` is documented as an opaque reference to a credential subject owned by another capability. `PasswordCredentialStorePort` keys credentials by that ID. Security's credential documentation says credential persistence is identity-neutral and preserves subject identifiers.

That contract is useful for credential ownership, but it does not prove that a `PrincipalId` is the same identifier as a `CredentialSubjectId`, nor does it express Person versus Organization type, binding purpose, evidence, lifecycle, or rebind policy. Do not conflate the two identifiers.

### A second external-identity reference exists

The Security repository's social-graph adapter contains `VerifiedIdentitySubjectProvider` and `OidcVerifiedIdentitySubjectProvider`, which expose an issuer/subject pair from a validated OIDC token as an ecosystem `IdentitySubjectRef`.

This is an external federated-identity reference for that adapter. It is not the Identity domain's `SubjectReference`, does not resolve to a canonical Person/Organization subject, and does not implement principal binding. Before adding another external-reference abstraction, Security and Identity should decide whether this adapter contract remains local to social graph or should consume a shared canonical external-identity contract.

## Documentation ownership conflict

The current Security `AGENTS.md` says: “Identity owns canonical users, principals, profiles and organization identity.” This conflicts with:
- Identity's current `AGENTS.md`, which assigns principals and authentication lifecycle to Security.
- Identity M13, which assigns principal ownership and principal-to-subject binding to Security.
- Security's own implementation, where `Principal` and `PrincipalId` live in `security-domain`.

The Security guidance is stale or imprecise. Correct it in the Security repository as a separately reviewed change: Identity owns canonical Person/Organization subjects and profiles; Security owns principals, authenticators, sessions, authentication lifecycle, and principal-to-subject association. Core/Tenancy owns tenant lifecycle and membership. This M14 PR does not edit Security.

## Contract recommendation (not implemented here)

Security should own the binding aggregate and persistence. The contract should reference Identity's stable typed `SubjectReference` without importing Identity domain implementation classes into Security domain. A neutral versioned contract module or a narrowly defined SPI DTO can carry:
- Security `PrincipalId`.
- Typed canonical subject identifier and subject type.
- Binding purpose/kind and lifecycle state.
- Provenance/evidence reference and effective timestamps.
- Revision/concurrency token and audit/event metadata.

The exact public type/package and whether the contract belongs in Security SPI or a shared capability-contract module must be decided with repository dependency graphs and release ownership in view. Avoid a cyclic Identity-domain ↔ Security-domain dependency.

Do not assume one-to-one cardinality. Support unlinked principals and service principals. Decide whether multiple human principals may bind to one Person, whether a principal may have more than one active binding, and how organization representation is modeled. A representative's authority to act for an Organization is a separate governed business/legal relationship; a subject binding alone must not grant that authority.

## Required follow-up gates

1. Correct the Security `AGENTS.md` ownership statement and align README/module documentation.
2. Define a shared, typed contract for `SubjectReference` without a domain dependency cycle; document versioning and release ownership.
3. Add Security-owned binding use cases, persistence, audit and lifecycle only after cardinality, evidence, rebind, revocation and service-principal policies are approved.
4. Audit Core/Tenancy's authoritative membership actor ID. Do not infer that it is `UserId`, `PrincipalId`, or `SubjectId` from UUID equality.
5. Audit downstream consumers of legacy `UserId` and `identity_users.id`; retain compatibility IDs during migration.
6. Add cross-repository contract and integration tests for unlinked principals, person and organization subjects, service principals, duplicate binding, rebind/revocation, tenant isolation, audit, event replay and migration rollback.

## Explicit non-goals

- No principal or binding aggregate/table in Identity.
- No new Identity-side principal-resolution API until Security's contract and authorization model are agreed.
- No automatic `sub`/email/username-to-Person matching.
- No assumption that `CredentialSubjectId` equals `PrincipalId`.
- No schema migration, API endpoint, event, or code dependency change.
- No edits to Security or Core/Tenancy repositories.

## Verification

Source/documentation audit only. Inspected Security's principal/authentication domain, HTTP principal construction, request security context, authentication/credential/authorization/tenant SPI contracts, credential verification documentation, Security agent guidance, and the social-graph OIDC subject provider.

No Maven build, unit test, database migration, CI run, or cross-repository integration test was executed.
