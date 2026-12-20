# M17 — Membership Subject and Trusted Actor Contract Design

**Status:** Cross-capability contract proposal; owner approval required  
**Baseline:** M13–M16 Identity subject/principal and Core/Tenancy membership audits  
**Scope:** Define the conceptual contract boundary for tenant membership subjects and the actors who perform membership lifecycle operations.  
**Non-goals:** No runtime API, Java type, dependency, event schema, persistence schema, migration, binding implementation, or Core/Security repository modification.

## 1. Decision summary

Membership subject and acting principal are different roles and must never share one field.

- **Membership subject** is the person or workload to which the tenant membership relationship belongs.
- **Acting principal** is the authenticated principal/workload that performs an invite, acceptance, suspension, reactivation, or removal.
- **Canonical Identity subject** represents a Person or Organization; it does not authenticate or grant tenant access.
- **Security principal** represents an authenticated identity; it does not by itself establish canonical Person identity or tenant membership.
- **Tenant membership** is a Core/Tenancy relationship; it does not grant application permissions or prove employment/organization affiliation.

Recommended direction for owner review:
- Human tenant membership should ultimately reference a canonical **Person** subject, allowing multiple login principals to represent the same person without duplicating memberships.
- Machine/service tenant membership should use an explicitly typed **service-principal** subject reference, not a fabricated Person.
- Organization access/membership semantics require a separate owner decision; do not silently treat an Organization subject as a human tenant member.
- Every membership state transition should record a trusted actor separately from the membership subject.

This is a target proposal, not an assertion that current Core/Tenancy code already follows it. Core/Tenancy and Security owners must approve the semantics before implementation.

## 2. Evidence from current repositories

### 2.1 Identity

Identity owns canonical Person/Organization subjects and currently exposes `SubjectReference(SubjectId, SubjectType)` from its domain module. It explicitly does not represent authentication, membership, role assignment, or authorization.

Identity's M15 design proposes a small versioned subject-reference contract artifact only after release/dependency topology is checked. It is not yet an approved published contract. Security must not depend on Identity aggregate/domain implementation classes.

### 2.2 Security

The inspected `andalus-ai/numou-security:main` source provides:

- `Principal(PrincipalId id, String handle, Set<TenantId> tenantIds)` in Security domain.
- `VerifiedPrincipalContext(Principal principal, TenantId tenantId)` in Security SPI.
- `CurrentPrincipalContextPort.current()/require()` as the read-only access port.
- `CurrentPrincipalContextAdapter` maps the already verified `CurrentSecurity` context into that SPI.
- `RequestSecurityFilter` builds a Principal from validated OIDC identity and tenant claims, resolves tenant scope through `TenantGuard`, and establishes the Security context.

Important limitations:
- `Principal` has no explicit principal-kind field distinguishing human, service, workload, or system actors.
- The current context is request-oriented and requires a tenant; it is not by itself a general background-job/service execution identity contract.
- A principal handle is display/audit context, not a stable actor identifier.
- The legacy Foundation request holder receives `holder.actor(principal.handle())`; this label must not be used as authoritative membership audit identity.
- The Security context does not include a canonical Identity `SubjectReference`. Do not infer one from JWT `sub`, username, email, or UUID.

Therefore Security's current verified context is the correct trust boundary to consume for authenticated HTTP actions, but it needs an explicit actor-kind and non-request execution design before it can support every membership workflow.

### 2.3 Core/Tenancy

The inspected `andalus-ai/numu:main` source currently uses:
- `UserRef(UUID)` as the `TenantMembership` member reference;
- raw `String actor` fields on invite, accept and remove commands;
- `AuditMeta.createdBy/updatedBy` as raw strings;
- membership events that identify the member but do not identify the actor.

The invite use case stores the raw actor string. The inspected accept/remove use cases currently do not consume their actor command fields. Foundation `ActorId(String)` is generic metadata, not proof of verified Security identity.

The meaning/owner of `UserRef` remains unresolved by source inspection. No equivalence to `SubjectId`, `PrincipalId`, legacy `UserId`, or OIDC issuer/subject is approved.

## 3. Target conceptual model

### 3.1 Membership subject

A future versioned Core/Tenancy contract should represent membership subjects as a closed, typed set, rather than one generic UUID:

| Subject kind | Stable reference | Owner | Intended use |
|---|---|---|---|
| Human person | Identity canonical Person subject reference | Identity owns the canonical subject; Core/Tenancy owns the membership relation | Tenant membership for a human, independent of which login principal is used |
| Service principal | Security service-principal reference | Security owns the principal and its lifecycle | Tenant membership for an explicitly provisioned machine/service identity |
| Organization | Not automatically included | Requires a separate domain/owner decision | Organization-to-tenant relationship may be sponsorship, ownership, participation or access; it is not automatically a human membership |

The actual transport/storage shape should be a discriminated union or equivalent closed typed model. It must carry a kind and a namespaced identifier; a raw UUID alone is insufficient.

A membership subject reference is not an authorization grant. A tenant member still needs explicit authorization for each protected action/resource.

### 3.2 Acting principal

The acting principal is recorded separately from the membership subject.

For an authenticated HTTP operation, the actor must be derived from Security's verified context, not from a command field, header, username, handle, or client-supplied UUID.

The target actor contract should contain:
- stable, namespaced actor reference (for example, Security principal namespace + PrincipalId);
- explicit actor kind supplied by the authoritative Security/workload identity contract;
- tenant context validated for the operation;
- authentication/execution provenance sufficient for audit;
- correlation/causation metadata and operation reason where applicable.

Do not use the principal handle as the actor ID. Do not accept a caller-supplied actor object as trusted merely because it is structurally valid.

### 3.3 System and asynchronous actors

Background jobs, event consumers, scheduled tasks and service-to-service operations may not have an HTTP request context.

They must establish a separately verified execution identity using Security's service/workload identity contract (or a future explicit system-actor contract). They must not fall back to:
- `ActorId.system()` or `ActorId.anonymous()` as proof of authorization;
- an absent request context;
- message headers or job payload actor strings;
- a copied request principal captured after the request ends.

If a workflow is genuinely system initiated, record the verified workload/system actor and the initiating user as separate causation metadata when available. Do not forge a human actor for a background process.

## 4. Ownership and dependency direction

| Concern | Owner | Must not own |
|---|---|---|
| Person/Organization canonical identity and subject reference | Identity | Credentials, sessions, tenant membership |
| Principal, authentication, principal kind, verified actor context and service identity | Security | Canonical Person/Organization aggregates, tenant membership lifecycle |
| Tenant membership lifecycle, subject reference use, membership audit/events | Core/Tenancy | Credential authentication, principal-to-subject binding persistence, business permissions |
| Neutral low-level primitives | Foundation | Identity equivalence, authentication proof, authorization semantics |

Integration direction:
1. Identity publishes or approves a small, versioned subject-reference contract; consumers do not import Identity domain aggregates.
2. Security exposes a stable verified actor-context contract, including explicit actor kind and service/background execution semantics.
3. Core/Tenancy defines the membership subject contract and membership lifecycle.
4. A composition/adapter module maps Security's verified context into Core/Tenancy's actor input and validates tenant scope.
5. The adapter must not create a dependency cycle among Identity, Security and Core/Tenancy.

Do not add Identity subject fields directly to Security's `Principal` until Security owner review establishes whether the relationship is single-valued, multi-valued, temporal, revocable, or purpose-specific. M13–M15 recommend a separate Security-owned binding aggregate for principal-to-subject relationships.

## 5. Command and audit contract requirements

Every state-changing membership operation must receive a trusted actor context independently of the membership subject.

| Operation | Subject | Actor | Required audit behavior |
|---|---|---|---|
| Invite | Intended membership subject | Inviter/admin/service | Record invitation creator and intended subject |
| Accept | Existing invited subject | Authenticated invitee or authorized administrator | Verify acceptor policy; record actual acceptor |
| Suspend | Existing member subject | Authorized administrator/service | Record actor, reason and transition |
| Reactivate | Existing member subject | Authorized administrator/service | Record actor, reason and transition |
| Remove | Existing member subject | Authorized administrator/service or governed self-removal | Record actual actor, reason and transition |

A human accepting an invitation must be proven to represent the invited membership subject under an explicit policy. An administrator accepting on behalf of another person must be recorded as the administrator, not as the member.

Events should carry distinct fields for:
- membership subject reference;
- acting actor reference and kind;
- tenant and membership identifiers;
- event ID, schema version, occurrence time and aggregate revision;
- correlation/causation and reason where appropriate.

Do not place bearer tokens, raw claims, passwords, session IDs, email addresses, phone numbers or unnecessary personal data in events/audit.

State changes and corresponding events/audit must be committed atomically using a proven transactional outbox or equivalent guarantee. Consumers must be idempotent and preserve actor provenance during replay.

## 6. Compatibility strategy

The existing `UserRef` contract must remain readable during migration. Do not reinterpret existing UUID values as Person SubjectId or Security PrincipalId.

Recommended staged migration:
1. Inventory every `UserRef`, legacy `UserId`, raw actor string and `ActorId` producer/consumer, persistence mapping, API, event and external integration.
2. Obtain Core/Tenancy decision on the actual semantic owner and lifecycle of existing `UserRef`.
3. Define a versioned membership-subject contract with explicit kind/namespace.
4. Define Security actor-kind and verified actor context contract, including non-HTTP executions.
5. Introduce explicit, evidence-backed mappings for legacy rows; preserve source IDs and mapping history.
6. Dual-read only with deterministic precedence and observability. Dual-write only after transactional/outbox guarantees are tested.
7. Migrate consumers, then deprecate legacy `UserRef`/raw actor contracts on a published schedule.

No automatic matching by UUID equality, email, phone, username, display name, OIDC `sub`, or handle is permitted. Ambiguous rows must remain unresolved and require a governed reconciliation workflow.

## 7. Security and correctness invariants

- No tenant membership is created or changed from an unverified actor context.
- Actor tenant scope must match the membership tenant, unless an explicitly authorized platform-level operation is defined and audited.
- A principal's tenant membership is not sufficient authorization to invite, suspend, reactivate or remove another member.
- Self-acceptance and self-removal rules must be explicit and tested.
- A principal-to-Person binding does not create tenant membership.
- A Person subject does not prove a current login principal.
- Service principals must be explicitly provisioned, tenant-bound and revocable.
- Cross-tenant membership lookup and mutation must fail closed.
- Missing actor context, invalid actor kind, stale membership revision, unavailable policy, or failed audit/outbox persistence must not result in a successful unaudited transition.

## 8. Owner decisions required before implementation

### Core/Tenancy
1. Confirm whether human membership should reference canonical Person subjects or remain account/principal-bound.
2. Define the actual meaning and lifecycle of existing `UserRef`.
3. Confirm whether service principals can be tenant members and how they are provisioned/revoked.
4. Decide whether organization-to-tenant association is separate from membership and define its owner.
5. Define invitation acceptance, administrator acceptance, self-removal and platform-operator rules.

### Security
1. Add/approve an explicit principal-kind contract (human/service/workload/system) without relying on handle heuristics.
2. Define verified actor context for HTTP, messaging, scheduled jobs and service-to-service operations.
3. Confirm how service principals are represented and how their tenant scope is validated.
4. Define how principal-to-subject binding is resolved when a workflow requires proof that a principal represents a Person.
5. Correct Security's current `AGENTS.md` ownership statement that says Identity owns principals; Identity owns canonical subjects, Security owns principals.

### Identity
1. Approve the small versioned subject-reference artifact and its dependency/release topology.
2. Confirm the Person/Organization reference contract and compatibility policy.
3. Keep principal binding out of Identity domain persistence.

## 9. Verification limits

This milestone is design-only:
- Inspected current Identity subject reference and M13–M16 decisions.
- Inspected Security Principal, VerifiedPrincipalContext, CurrentPrincipalContextPort, adapter, RequestSecurityFilter and AGENTS.md on `andalus-ai/numou-security:main`.
- Reused M16's inspected Core/Tenancy evidence.
- No runtime code, contract artifact, API, schema, migration, or external repository was changed.
- No Maven build, unit/integration test, runtime test, database inventory, or CI run was performed.
- Owner decisions in Section 8 remain open; this proposal is not approval to implement the target model.

## 10. Acceptance criteria for M18

- Core/Tenancy and Security approve membership-subject and actor semantics.
- Identity subject-reference artifact ownership and release topology are verified.
- Security principal-kind and verified execution actor contracts cover HTTP and background/service operations.
- The adapter dependency direction is demonstrated without cycles.
- A migration inventory identifies all legacy member and actor consumers.
- Contract tests cover member/actor separation, tenant mismatch, self-acceptance, administrator action, service actor, background execution, replay and audit/outbox atomicity.
