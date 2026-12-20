# M16 — Core/Tenancy Membership Actor Audit

**Status:** Source audit and migration gate  
**Scope:** Read-only inspection of `andalus-ai/numu` Core/Tenancy and Foundation contracts, with Identity's canonical subject and Security's principal boundary as the comparison baseline.  
**Non-goals:** No Core, Security, or Identity runtime contract/schema changes; no ID conversion, backfill, or principal-to-subject binding implementation.

## 1. Executive finding

Core/Tenancy currently models a tenant member with Foundation `UserRef(UUID)`. The inspected membership commands separately carry an untyped `String actor` in some operations. The inspected membership events identify the member but do not identify the actor who performed the operation.

The source does **not** establish that `UserRef.value` is a canonical Identity `SubjectId`, Security `PrincipalId`, legacy Identity `UserId`, OIDC subject, or any other particular identifier. UUID representation is not an identity contract.

Therefore, the current source is insufficient to safely map tenant membership members or historical membership actors to canonical subjects or Security principals. This is a migration blocker, not a reason to infer equivalence.

## 2. Inspected source evidence

Repository: `andalus-ai/numu`, default branch `main`.

| Source | Observed contract | Consequence |
|---|---|---|
| `core/foundation/numou-foundation-domain/.../ref/UserRef.java` | `UserRef(UUID value)`; Javadoc calls it a lightweight cross-domain reference to a User identity. | The type is semantically named User, but does not identify which bounded context owns the referenced record or prove a mapping to SubjectId/PrincipalId. |
| `core/tenancy/tenancy-domain/.../membership/TenantMembership.java` | Aggregate stores `TenantId`, `UserRef user`, member type/status and `AuditMeta`. | Membership target is a UserRef; no typed actor or canonical subject is stored on the aggregate. |
| `InviteTenantMemberCommand.java` | Carries `tenantId`, `UserRef user`, member type and `String actor`. | Member and inviter are conceptually distinct, but actor is an untyped string. |
| `InviteTenantMemberUseCase.java` | Uses `AuditMeta.initial(command.actor(), Instant.now())`; passes `command.user()` to the aggregate. | Invite audit stores the supplied actor string as createdBy/updatedBy; source does not show validation or resolution to a verified Security principal. |
| `AcceptTenantMembershipCommand.java` and `RemoveTenantMemberCommand.java` | Both carry `String actor`. | Actor is present in the command shape. |
| `AcceptTenantMembershipUseCase.java` and `RemoveTenantMemberUseCase.java` | Load by tenant + membership ID, transition aggregate, save; do not consume command.actor(). | Accept/remove actor is currently dropped by these use cases; no actor is recorded in the resulting aggregate audit metadata or domain event. |
| `TenantMemberInvited.java`, `TenantMemberAccepted.java`, `TenantMemberRemoved.java` | Events contain event ID/time, tenant ID, membership ID and `UserRef user`. | The event identifies the membership subject, not the actor who initiated the transition. |
| `AuditMeta.java` | `createdBy` and `updatedBy` are untyped strings. | Audit metadata has no typed actor namespace or principal provenance. |
| `core/foundation/.../application/context/ActorId.java` | Generic string wrapper; supports `system` and `anonymous`. | A typed generic ActorId exists, but inspected membership commands/audit/event contracts do not use it. It is not intrinsically a Security PrincipalId. |
| `TenantMembershipRepository.java` | Lookup by `(TenantId, TenantMembershipId)`, and by `(TenantId, UserRef)`. | Repository membership identity is tenant-scoped and keyed by UserRef; no principal/subject resolution is exposed here. |

The repository also contains architecture documentation distinguishing `UserId`-based Organization membership from `UserRef`-based Tenant membership and canonical Party identity. That is further evidence that these concepts must remain distinct until explicit contracts and migration evidence are approved.

## 3. Identity and actor taxonomy

Keep these identifiers separate:

- **Membership subject:** the account/person/subject that is a member of a tenant. The current Core/Tenancy representation is `UserRef`.
- **Acting actor:** the authenticated human principal, service principal, or system process that performs invite/accept/remove/suspend/reactivate.
- **Security PrincipalId:** Security-owned authenticated principal identifier; not automatically the membership subject.
- **Identity SubjectReference:** typed reference to a canonical Person or Organization; not proof of authentication or membership.
- **Legacy UserId / UserRef:** legacy or generic user references; do not reinterpret their UUID payload as another identifier.
- **OIDC issuer + subject:** external federation identity; not a canonical subject or principal unless an explicit verified mapping exists.
- **ActorId:** Foundation's generic string identifier wrapper; not proof that its value came from a verified authentication context.

One human may have multiple principals, and service/system actors may have no Person/Organization subject. Conversely, a canonical Person or Organization may exist without a Security principal. A membership subject and the actor changing that membership are therefore different relationship roles.

## 4. Ownership and target boundaries

1. **Identity** owns canonical Person/Organization subjects and the typed `SubjectReference` contract.
2. **Security** owns principals, authentication context, principal-to-subject binding, and evidence/audit for binding lifecycle.
3. **Core/Tenancy** owns tenant membership lifecycle and its membership-subject contract.
4. **Foundation** may provide neutral primitives, but must not become the owner of identity equivalence or authentication semantics.
5. A principal-to-subject binding does not create, activate, or remove tenant membership.
6. A tenant membership does not establish employment, organization affiliation, representative authority, or a fine-grained permission grant.

The current `UserRef` needs an owner decision: does it identify a legacy login account, a Security principal, a canonical Person, or a distinct tenant-member account record? Current source does not answer this.

## 5. Required contract direction before implementation

### 5.1 Separate member reference from actor context

Do not overload the membership subject field with the actor. The future command boundary should carry two independently validated values:

- a **membership subject reference**, using the explicitly approved Core/Tenancy subject model;
- a **trusted actor context**, derived by the authenticated application boundary from Security's verified principal context.

The actor context should preserve actor kind (human, service, system) and a stable, namespaced identifier. An arbitrary request-body string must not be accepted as proof of the actor. A client-supplied actor value may be retained only as an untrusted correlation/display hint, never as authoritative audit provenance.

### 5.2 Audit every state-changing operation

Invite, accept, remove, suspend and reactivate should consistently record the actor, time, reason/correlation metadata where applicable, and membership revision. Events should distinguish:
- the membership subject;
- the actor who caused the transition;
- the tenant and membership identifiers;
- event identity/time and schema version.

For an invite accepted by its intended member, the authenticated acceptor should be checked against the invitation's intended membership subject by a defined policy. An administrator accepting or removing another member must be represented as that administrator/service actor, not as the member.

### 5.3 Keep cross-capability dependencies acyclic

Core/Tenancy must not depend on Identity domain aggregates or Security adapter internals. The integration should use a small stable contract/SPI at the application boundary. Security supplies verified actor context; Identity supplies canonical subject references where approved; Core/Tenancy owns membership semantics and persistence.

Do not put principal-to-subject binding storage in Identity. Do not introduce a Foundation catch-all type that silently equates ActorId, UserRef, PrincipalId and SubjectId.

## 6. Open owner decisions

These questions require Core/Tenancy and Security owners to answer before implementation:

1. What record and lifecycle does `UserRef` identify today? Is it a legacy User account, Security principal, canonical person, or a separate account/member record?
2. Is tenant membership intended to attach to a login principal/account or to a canonical Person/Organization subject? How should multiple principals for one person behave?
3. Can organizations, service principals, and machine identities be tenant members? Which member types are supported and how are they represented?
4. What is the authoritative verified actor context for commands invoked by HTTP, messaging, scheduled jobs, and internal workflows?
5. What should happen to historic rows/events whose actor field is missing, blank, or an unqualified string?
6. Which consumers use `UserRef`, `ActorId`, `UserId`, or raw actor strings, and what compatibility window is required?

## 7. Migration and safety gates

Before any mapping/backfill:
- inventory every producer, consumer, persistence mapping, event schema, API and token claim using UserRef/UserId/ActorId/actor strings;
- document authoritative source and target for each mapping, including issuer/provider and tenant scope where relevant;
- require explicit evidence/provenance and review for ambiguous or conflicting records;
- preserve original identifiers and mapping history; make migration idempotent and reversible;
- do not match by UUID equality, email, phone, username, display name, or OIDC `sub` alone;
- test multi-principal-per-person, unlinked service principals, cross-tenant isolation, invitation acceptance, actor attribution, retries and replay;
- ensure events and audit records are committed consistently with membership state (transactional outbox or an equivalent proven guarantee).

No automatic conversion from `UserRef` to `SubjectId` or `PrincipalId` is approved by this audit.

## 8. Verification and limitations

- Read-only source inspection of the listed Core/Tenancy and Foundation files on `andalus-ai/numu:main`.
- Reviewed Identity's existing canonical `SubjectReference` and M13–M15 ownership decisions as the comparison baseline.
- No Core/Tenancy or Security files were modified.
- No exhaustive consumer proof, database schema/data inventory, runtime trace, build, tests, migration, or CI run was performed.
- The audit identifies a concrete contract gap; it does not claim the repository-wide membership migration inventory is complete.

## 9. Acceptance criteria for the next implementation milestone

- Core/Tenancy owner confirms the semantic target of UserRef and membership cardinality.
- Security owner confirms the trusted actor context and principal lifecycle contract.
- All membership commands consistently receive trusted actor context; no actor is silently discarded.
- Membership audit and events capture both member and actor distinctly.
- Compatibility and historical-data migration are documented and tested.
- Identity/Core/Security contracts remain dependency-cycle-free and tenant isolation is preserved.
