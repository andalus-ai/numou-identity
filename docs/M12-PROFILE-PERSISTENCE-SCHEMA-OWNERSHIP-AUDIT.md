# M12 — Profile Persistence and Schema Ownership Audit

## Outcome

This milestone is an architecture and migration-readiness audit. It deliberately does **not** add profile tables, JPA entities, Hibernate mappings, or a Flyway migration. The current V1 schema does not yet provide a safe ownership baseline for profile persistence.

The M12 branch is stacked on M11 because the profile application ports and service are still under review in PR #12.

## Findings from the existing adapter

The current Flyway migration `V1__identity_rbac.sql` creates several distinct capability concerns in one migration:

| Existing table(s) | Current concern | Target ownership / action |
|---|---|---|
| `identity_users` | Legacy login/account record with email, password hash, display name and status | Security/account capability. Preserve as a legacy source during transition; do not equate its UUID with `Person.SubjectId`. |
| `tenants` | Tenant lifecycle and tenant status | Core/Tenancy. Identity must not own a second tenant lifecycle. |
| `tenant_memberships` | User-to-tenant membership lifecycle | Core/Tenancy. Reconcile actor reference from legacy User to Security principal before migration. |
| `tenant_roles`, `identity_permissions`, `tenant_role_permissions`, `tenant_user_roles`, `authorization_policies` | Roles, permissions, assignments and policy evaluation data | Security/Authorization. The `identity_*` table prefix does not establish Identity capability ownership. |
| `service_accounts`, `service_account_credentials`, `service_account_roles` | Machine principals and their credentials/role assignments | Security. |
| `membership_invitations` | Invitation workflow for tenant membership | Core/Tenancy owns membership lifecycle; Security may own token/challenge mechanics. Split workflow data from credential/challenge material. |
| `identity_outbox` | Event publication records | Ownership follows the aggregate/event producer; prefer the shared platform outbox contract where one exists. Do not create a second generic outbox. |
| `identity_security_audit` | Security decision/audit records | Security/Compliance, not canonical Identity profile storage. |

The adapter also has a `UserEntity` mapped to `identity_users`. Its repository currently reads by user ID/email and writes account credentials. This is a legacy account repository, not a profile repository. It does not map the new Person or Organization aggregates.

## Profile persistence gaps

No existing V1 table stores the M5–M8 profile model:

- Person and Organization profile roots keyed by canonical `SubjectId`.
- Multiple contact points and postal addresses, including purpose, label and primary selection.
- External identity references (provider key and opaque external subject only).
- Typed, namespaced, versioned scalar profile attributes.
- Profile aggregate revision for optimistic concurrency.

There is therefore no safe existing table to reuse for these aggregates. In particular, `identity_users` must not be extended with profile columns as a shortcut: it conflates an account/login record with a canonical person subject and would block people without accounts.

## Required decisions before the first profile migration

1. **Resolve migration ownership.** Core/Tenancy and Security owners must identify the authoritative homes for tenants, memberships, authorization and account credentials. The existing V1 migration is historical schema, not proof of current capability ownership.
2. **Define the subject-to-principal relationship.** A Person may exist without a login account; a Security principal may be linked to a Person, but neither identifier is interchangeable. Define a durable, auditable link and migration strategy before account/profile backfill.
3. **Define profile visibility.** Person/Organization are canonical subjects, while access is authorized in a tenant context. Specify whether profiles are globally canonical with tenant-scoped access grants, or whether any profile data is tenant-specific. Do not infer tenant ownership from the caller's tenant ID or add a tenant column by habit.
4. **Define cross-tenant uniqueness policy.** Decide whether normalized email/phone values are globally unique, scoped by subject, or may be shared (e.g. family/shared office contacts). Enforce the chosen policy transactionally and with matching database constraints. Aggregate-local duplicate checks are not enough.
5. **Define attribute namespace governance.** The owning capability must publish the schema/version and validation rules for its namespace. Persistence must not turn typed scalar attributes into an unrestricted JSON business-data store.
6. **Choose one persistence model.** The adapter currently combines Hibernate Reactive/Panache, reactive PostgreSQL and JDBC PostgreSQL/Flyway. Before profile persistence, document which transaction/session model owns writes and how Flyway schema validation is coordinated. Do not mix JDBC and reactive transactions for one aggregate write.
7. **Specify optimistic concurrency.** Persist a monotonic revision and implement compare-and-set updates. A stale write must fail without partial contact/address/attribute changes. Database constraints and transaction rollback must cover the entire aggregate.
8. **Specify deletion and retention.** Define archival/deactivation, personal-data correction, retention and erasure behavior with the relevant capability owners before adding cascading foreign keys.

## Recommended profile storage shape (design only)

After the decisions above, prefer aggregate-root tables plus child collections:

- A person-profile root keyed by `subject_id`, with a nonnegative `revision`.
- An organization-profile root keyed by `subject_id`, with a nonnegative `revision`.
- Child rows for contact points, postal addresses, external identity links and typed profile attributes, each with stable row IDs and an explicit owning profile key.
- Database constraints for one primary contact/address per applicable purpose, unique external identity tuple per profile, bounded attribute type/value representation, and referential integrity.
- No credential, password, token, challenge, membership, role, or authorization columns in profile tables.

This is not a final schema. Table names, tenant scope, normalized contact uniqueness and deletion semantics remain blocked on the decisions above.

## M11 application-port review notes

The M11 profile repository ports are deliberately aggregate-specific and do not accept a tenant ID. The application service performs authorization with an explicit tenant context before repository access. This is acceptable only if profile repositories are treated as internal ports and all access paths are forced through the authorized application service.

Before production adapters are introduced:
- Keep repository implementations package/module-internal where practical; do not expose them as an alternate public access path.
- Ensure inbound APIs never accept a serialized aggregate as a trusted command. Map validated request DTOs into explicit application commands.
- Add application tests proving authorization is completed before any repository call, including denial and membership failure cases.
- Confirm the six permission codes used by M11 are provisioned and supported by the Security policy model. Do not silently seed them into the legacy Identity migration.
- If the domain policy becomes tenant-scoped rather than globally canonical, revise both repository ports and authorization model explicitly before implementing persistence.

## Exit criteria for profile persistence implementation

M12 is complete as an audit milestone when this decision record is reviewed by the relevant owners. A later implementation milestone may add persistence only after ownership and visibility decisions are recorded, with PostgreSQL integration tests for:
- create/read/reconstitute for both aggregate types;
- child collection round-trips and primary-selection constraints;
- concurrent updates and stale revision rejection;
- transaction rollback on invalid child state or constraint violation;
- cross-tenant authorization and no cross-tenant data disclosure;
- migration from the agreed canonical subject source, without silently converting legacy users into people.

## Verification

This milestone changes documentation only. No Maven build, PostgreSQL instance, Flyway migration, or integration test was run. The findings above are based on source inspection of the current V1 migration, adapter configuration, UserEntity/UserRepository mapping and M11 application contracts.
