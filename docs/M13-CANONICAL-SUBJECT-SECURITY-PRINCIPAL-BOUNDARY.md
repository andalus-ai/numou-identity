# M13 — Canonical Subject and Security Principal Boundary

## Decision

Identity owns canonical Person and Organization subjects. Security owns principals and authentication lifecycle. The association between a Security principal and a canonical subject is a Security-owned binding that references Identity's stable, typed `SubjectReference` contract.

Identity must not create or own a second authentication principal, credential store, session model, or authorization identity. Security must not copy canonical Person/Organization profile data into its principal record.

This is a boundary decision and migration contract. It intentionally introduces no principal table, foreign key, new identity aggregate, or cross-repository dependency until the Security SPI and principal model are reviewed together.

## Current model audit

The current Identity code has two distinct identity models:

| Model | Identifier | Current meaning | Target treatment |
|---|---|---|---|
| `Person` | `SubjectId` | Canonical natural person; legal name and subject lifecycle | Long-term canonical person |
| `Organization` | `SubjectId` | Canonical legal organization; jurisdiction and registration identity | Long-term canonical organization |
| `User` | `UserId` | Legacy account-like identity aggregate with email, display name and account status | Compatibility/migration source; do not treat as canonical Person |
| `UserEntity` | UUID in `identity_users` | Persistence representation for the legacy User model | Transitional persistence; do not extend as the Person table |

The identifiers are separate types and must remain separate until an explicit migration maps existing records. Matching UUID values, email addresses, names, or phone numbers are not proof that two records represent the same entity.

The current `SubjectReference` is already a suitable minimal cross-capability reference: a stable `SubjectId` plus `SubjectType`. It explicitly carries no authentication, tenant membership, role, or authorization semantics.

## Ownership model

### Identity owns

- Person and Organization canonical subject records and lifecycle.
- PersonProfile and OrganizationProfile, including contact points, addresses, external identity references and governed typed attributes.
- Stable `SubjectId`, `SubjectType` and `SubjectReference` contracts.
- Subject lookup and profile application use cases, subject to explicit authorization at the application boundary.

### Security owns

- Human, machine and federated principals.
- Principal identifiers, credential authenticators, MFA, sessions, federation and authentication state.
- The binding from a principal to an Identity subject, including binding lifecycle, verification/proof requirements, audit and policy.
- Principal-to-tenant membership integration with Core/Tenancy; Security does not become the owner of tenant lifecycle.
- Authorization decisions and their audit trail.

### Core/Tenancy owns

- Tenant lifecycle, tenant membership and tenant context.
- The authoritative tenant membership identifier and membership lifecycle.

### Other capabilities own

- Customer, employee/worker, supplier, merchant, driver, contact-person, representative and similar business roles/relationships.
- They store typed references to canonical subjects and their own relationship metadata. They must not add role-specific fields to Person or Organization.

## Principal-to-subject binding contract

The Security-owned binding should reference Identity through the existing typed `SubjectReference` concept and should contain, at minimum:

- Stable Security `PrincipalId`.
- Typed Identity subject reference (`SubjectId` + `SubjectType`).
- Binding kind/purpose, distinguishing a human acting as themselves from a representative or other explicitly governed relationship.
- Lifecycle state and effective timestamps.
- Provenance/issuer and the evidence or approval reference required by the Security policy.
- Revision for concurrency and immutable audit history for create, change, revoke and rebind operations.

This list is a contract requirement, not a prescribed physical schema. Security must define exact principal and binding types with its own domain model.

### Cardinality and policy

Do not assume a one-to-one relationship:

- A Person can exist without any Security principal.
- An Organization can exist without any Security principal.
- A human principal may be unlinked until a trusted linking workflow completes.
- Multiple principals may represent the same Person where account recovery, federation, or explicitly supported multi-account scenarios require it.
- A principal must not silently switch from one subject to another. Rebinding requires an explicit privileged workflow, evidence, audit and revocation of the previous binding.
- Machine/service principals may have no Person binding. If a machine principal acts on behalf of an Organization, represent that as a separate, explicit and governed relationship—not by pretending the service principal is a human Person.
- A representative's authority to act for an Organization is a business/legal relationship with scope and validity; a simple principal-to-subject binding is not sufficient to grant that authority.

Security must settle exact uniqueness constraints and supported cardinalities before implementing the binding table or API.

## Legacy User migration

The legacy `User` model must not be merged into `Person` by renaming `UserId` to `SubjectId`, sharing a UUID namespace, or copying email into a profile contact.

Required migration sequence:

1. Inventory all Identity, Security, Tenancy and external capability references to `UserId` and `identity_users.id`.
2. Identify existing Security principals and determine whether the legacy user row is itself a principal, a profile-like record, or a transitional account record. The current Identity repository alone cannot answer this.
3. Create or resolve canonical Person subjects only when supported by authoritative evidence and the agreed duplicate-resolution process. Do not auto-create Person records for service accounts.
4. Create explicit Security-owned principal-to-subject bindings with provenance. Do not use email equality as an automatic linking rule.
5. Migrate foreign references capability by capability, preserving old IDs as external/legacy references during a compatibility window.
6. Reconcile email and display-name data with PersonProfile/contact data under an agreed source-of-truth and verification policy.
7. Deprecate legacy User use cases and persistence only after all consumers have migrated, with rollback and reconciliation procedures.

No destructive migration or automatic backfill is authorized by this document.

## API and event integration

- Cross-capability contracts use `SubjectReference`, not serialized Person/Organization aggregates.
- Security may publish principal-binding lifecycle events containing principal ID, typed subject reference, binding state, revision and event metadata. Events must not contain credentials, tokens, challenge material or unnecessary personal data.
- Identity subject lifecycle events must not imply that a principal is authenticated or authorized.
- Consumers must be idempotent and tolerate delayed, duplicated and out-of-order events using event IDs and aggregate revisions.
- A subject reference is not an access token, membership grant, role, legal mandate or authorization decision.
- Avoid synchronous circular calls. Define a narrow SPI/event contract and assign one owner for binding truth.

## Required cross-repository review before implementation

1. Review the actual principal model and public SPI in `numou-security` / `numou-security-spi`.
2. Confirm whether Security already has a subject reference, external identity link or principal association model; extend it rather than duplicating it.
3. Confirm Core/Tenancy's canonical membership actor identifier and its migration from legacy User IDs.
4. Inventory all repositories consuming `UserId`, `identity_users`, or the legacy user API.
5. Agree principal-to-subject cardinality, binding purpose, proof/approval workflow, audit and rebind policy.
6. Agree legacy User deprecation/versioning and the migration/rollback plan.

## Implementation gate

Only after the cross-repository review should a follow-up milestone add or adjust:
- Security-owned principal-to-subject binding aggregate and persistence.
- A versioned SPI/event contract shared by Security and Identity.
- Identity-side subject lookup/resolution APIs if the existing application ports do not already provide them.
- A migration adapter for legacy User records and downstream references.
- Integration tests for unlinked principals, person/organization binding, service principals, duplicate/rebind denial, tenant isolation, audit, event replay and rollback.

Do not implement the binding table in Identity or add a direct dependency from Identity domain to Security domain.

## Verification and source notes

This audit inspected the merged Identity main branch, including `Person`, `Organization`, `SubjectId`, `SubjectReference`, `SubjectType`, `User`, `UserId`, `UserRepository`, `UserEntity`, and the M12 schema ownership record.

The current `User` aggregate and `UserEntity` are not identical to earlier M11 branch snapshots. In particular, the current main-branch `UserEntity` does not map a password hash, and the current `UserRepository` port does not expose credential operations. The V1 SQL migration still contains a legacy `password_hash` column. This mismatch must be reconciled with Security and the migration history; it is another reason not to infer principal ownership from the table name or historical schema alone.

No Security or Core/Tenancy repository was modified in this milestone. No Maven build, database migration, or integration test was run.
