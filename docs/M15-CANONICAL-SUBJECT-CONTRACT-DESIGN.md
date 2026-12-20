# M15 — Canonical Subject Contract and Security Binding Design

## Status

Design decision proposal for cross-repository review. This document does not introduce a published artifact, Java type, persistence model, API, or runtime behavior. Security and Core/Tenancy owners must review the contract before implementation.

## Decisions

1. Identity remains the source of truth for canonical Person and Organization subjects and their typed reference.
2. Security remains the source of truth for principals and the principal-to-subject binding lifecycle.
3. Core/Tenancy remains the source of truth for tenant lifecycle and membership. A subject binding does not create tenant membership.
4. A principal's credential subject, OIDC issuer/subject, Security PrincipalId, Identity SubjectId, and tenant membership actor ID are distinct identifiers unless an explicit, audited mapping says otherwise.
5. The cross-capability contract must be a small, versioned data contract. It must not expose Identity aggregates or import Security domain types.

## Current baseline

Identity currently exposes `SubjectReference(SubjectId, SubjectType)` in `numou-identity-domain`. It is typed and intentionally carries no authentication, membership, role, or authorization semantics.

Security currently exposes:
- `PrincipalId` and `Principal` in its domain.
- `VerifiedPrincipalContext(Principal, TenantId)` and `CurrentPrincipalContextPort` in Security SPI.
- No subject reference on `Principal` or `VerifiedPrincipalContext`.
- No principal-to-subject binding/resolution port.
- `CredentialSubjectId` for credential storage, which is not a typed canonical subject association.
- `IdentitySubjectRef(issuer, subject)` in the social-graph integration, which represents an external federated identity, not the canonical Identity subject.

The current Security `AGENTS.md` also incorrectly describes Identity as owning principals. Security's own code places `Principal` and `PrincipalId` in Security. Correct that ownership wording in Security before implementing this design.

## Contract placement recommendation

Create a small Identity-owned published contract artifact/module (working name: `numou-identity-contract`) separate from Identity's aggregate/domain implementation. It should contain only stable cross-capability reference values and serialization compatibility rules.

The contract should expose a versioned canonical subject reference with:
- `subjectId`: opaque UUID value.
- `subjectType`: stable wire code, initially `person` or `organization`.
- A documented schema/contract version at the event or API envelope boundary, not encoded into the subject identifier.

The existing `SubjectReference` can remain the Identity domain value object. The contract DTO must be mapped explicitly to/from it at the Identity boundary. Do not move aggregate behavior or profile types into the contract artifact.

### Dependency direction

- Identity domain may depend on the neutral contract only if the implementation proves that doing so does not create a cycle; alternatively, keep the existing domain type and provide explicit adapter mapping.
- Security SPI may depend on the small contract artifact.
- Security domain must not depend on Identity domain or aggregate implementation.
- Identity domain/application must not depend on Security domain or adapter.
- The contract artifact must not depend on Quarkus, persistence, HTTP, Security, Tenancy, or business verticals.
- Do not place this contract in a broad Foundation module merely because it is shared. It is Identity-owned semantics and should not become a generic catch-all.

This is a recommendation, not a mandate to create the module before checking Maven reactor and release topology. If a stable existing published contract artifact already fits these rules, reuse it rather than creating a duplicate.

## Security-owned binding model

Security should own the binding aggregate and its persistence. The minimum conceptual record is:

| Field | Meaning |
|---|---|
| Binding ID | Security-generated stable identifier |
| Principal ID | Security principal being associated |
| Subject reference | Typed canonical Identity subject reference |
| Purpose | Explicit relationship kind, e.g. self identity or governed representation |
| Status | Pending, active, suspended, revoked, or another reviewed lifecycle |
| Provenance | Issuer/source and evidence or approval reference |
| Effective interval | When the association is valid |
| Revision | Optimistic concurrency version |
| Audit metadata | Actor, reason, timestamps and correlation/event identifiers |

Do not persist personal profile data, credentials, raw tokens, password hashes, or verification challenge material in the binding.

### Cardinality and constraints requiring owner approval

Do not encode a one-to-one assumption until Security approves:
- Whether a principal can have one or multiple active subject bindings.
- Whether multiple human principals may bind to one Person.
- Whether organization subjects may be bound directly to human principals, or only through an explicit representation relationship.
- Whether service principals may have a subject binding at all.
- Whether a principal can be rebound, and the required evidence, approvals, audit and revocation behavior.
- Whether a subject can be deleted/merged and how bindings react to subject lifecycle changes.

A representative's authority to act for an Organization is not implied by a subject binding. It is a separately governed legal/business relationship with scope, validity and authorization policy.

## Proposed Security SPI shape (conceptual only)

Security SPI may expose a narrow read contract to resolve the current verified principal's active canonical subject binding, plus Security-owned commands for bind/rebind/revoke.

Illustrative read result (not Java source/API yet):
- `principalId`
- optional typed canonical subject reference
- binding ID and revision
- binding purpose and status

The read port must derive the principal from Security's verified execution context; it must not accept a principal ID from an untrusted request payload as the identity of the caller. Administrative commands may target another principal only through explicit authorization, tenant scope and audit.

Do not add the subject reference directly to Security's domain `Principal` until lifecycle and cardinality decisions prove it is a stable intrinsic property. A principal may be unlinked or have multiple governed associations. Prefer a dedicated binding aggregate and a separately resolved context projection.

## Tenant and membership semantics

The binding is not a membership grant. The verified tenant context continues to be established by Security using the authoritative Core/Tenancy membership contract. Core/Tenancy must decide and document its canonical membership actor identifier and migration from legacy user IDs.

Until that audit is complete:
- Do not equate `UserId`, `identity_users.id`, `PrincipalId`, `CredentialSubjectId`, `SubjectId`, or an OIDC `sub`.
- Do not use subject binding to infer membership or tenant access.
- Do not add tenant ID to the canonical Identity subject reference; a canonical Person/Organization may be used across multiple tenant contexts.
- If profile data later needs tenant-specific visibility, model that explicitly in profile/application authorization and persistence rather than making the canonical subject tenant-owned.

## External federation identity

Keep issuer/subject from OIDC distinct from the canonical subject reference:
- External reference: issuer + provider subject, scoped to a trusted provider namespace.
- Canonical reference: Identity subject ID + subject type.
- Principal: Security actor ID.
- Binding: audited Security-owned association between a principal and a canonical subject.

A trusted authentication/federation workflow may resolve an external reference to a principal and then apply a separately approved binding workflow. Never match external issuer/subject, username, email, or phone directly to a Person without authoritative evidence and an auditable linking process.

## Events and API compatibility

If Security publishes binding lifecycle events, they should include:
- event ID and schema version;
- binding ID and revision;
- principal ID;
- typed canonical subject reference;
- purpose and lifecycle state;
- effective timestamp and minimal audit/provenance reference.

Events must not contain credentials, tokens, contact values, profile attributes, or unnecessary personal data. Consumers must be idempotent and handle duplicate/out-of-order delivery by event ID and aggregate revision. Event publication must use the producer's transactional outbox.

No event names or wire schemas are fixed by this design. They require a separate compatibility review and contract tests.

## Implementation sequence

1. Security owner corrects `AGENTS.md` ownership wording and confirms Security owns principals and binding lifecycle.
2. Core/Tenancy owner documents the membership actor ID and compatibility migration.
3. Identity and Security agree the contract artifact, stable wire codes, serialization, release/version policy and dependency graph.
4. Security approves cardinality, purpose, proof/evidence, rebind, revocation, service-principal and subject-merge behavior.
5. Implement the contract artifact and consumer compatibility tests.
6. Implement Security binding aggregate, repository, migrations, application commands, authorization, audit and outbox.
7. Add a verified-context projection only after the read semantics are defined.
8. Integrate Identity only where a real use case needs subject lookup or profile access; preserve Identity's authorization boundary.
9. Migrate legacy IDs with explicit mapping, reconciliation, rollback and consumer-by-consumer compatibility windows.

## Required tests before production

- Serialization round-trip and unknown subject type handling.
- Contract compatibility between independently versioned Identity and Security artifacts.
- Principal without a binding and service principal without a binding.
- Person and Organization subject references.
- Duplicate and conflicting binding rejection according to approved cardinality.
- Rebind requires privileged workflow, evidence and audit; stale revision is rejected.
- Revocation and subject lifecycle behavior.
- Tenant membership remains independently enforced; cross-tenant isolation.
- Outbox atomicity, duplicate delivery, replay and out-of-order event handling.
- Legacy ID mapping, rollback and reconciliation.
- No profile, credential or token leakage in contract/event payloads.

## Open owner decisions

| Owner | Decision needed |
|---|---|
| Identity | Contract artifact ownership, wire codes, subject lifecycle/merge behavior |
| Security | Binding cardinality, purpose, proof, audit, rebind/revoke, service principals |
| Core/Tenancy | Canonical membership actor ID and legacy migration |
| Platform/release | Artifact publication, compatibility matrix and dependency alignment |

## Non-goals

- No implementation of principal binding in Identity.
- No Security or Core/Tenancy repository edits in this Identity milestone.
- No assumption that the current OIDC-derived principal UUID is a canonical subject ID.
- No migration or automatic linking based on matching identifiers or contact data.
- No tenant membership or authorization inferred from a subject reference.
- No new API, database schema, event implementation or runtime dependency.

## Verification

Design and source-contract review only. The existing Identity `SubjectReference`, Security `Principal`, `PrincipalId`, `VerifiedPrincipalContext`, `CurrentPrincipalContextPort`, and credential subject contract were inspected. No code, build, test, migration or CI workflow was run.
