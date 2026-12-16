# M11 — Profile application contracts

## Purpose

M8 established canonical PersonProfile and OrganizationProfile aggregates. M11 adds the application boundary without adding database mappings, HTTP endpoints, or changing the legacy User workflows.

## Contracts introduced

- PersonProfileRepository and OrganizationProfileRepository are separate aggregate-specific ports.
- VersionedProfile carries a detached aggregate plus its persisted revision.
- ProfileApplicationService exposes find/create/update operations for each aggregate.
- Every operation requires an explicit tenant ID and calls AuthorizationService before touching a repository.
- Updates require an expected revision. Adapter implementations must execute an atomic compare-and-set and fail with ProfileConcurrencyException on stale revisions.

## Ownership and security

Identity owns canonical person and organization profile data. The repository key is the canonical SubjectId, not UserId. A User is not silently treated as a Person.

The service delegates tenant membership and permission evaluation to the existing AuthorizationService, which uses the Security authorization port and Core/Tenancy membership port. The service does not trust SubjectId, UserId, profile attributes, or caller-supplied role claims as authorization evidence.

The permission names introduced by this boundary are:
- identity.person-profile.read / create / update
- identity.organization-profile.read / create / update

The Security integration must register/authorize these permissions before enabling the use cases in a deployed application.

## Deliberate non-goals

- No JPA/Hibernate entities, SQL schema, Flyway migration, or persistence adapter.
- No REST/GraphQL resources or public transport DTOs.
- No direct dependency on Quarkus, Security internals, or Core/Tenancy internals.
- No cross-subject contact uniqueness implementation; this belongs in a transactional persistence adapter with database constraints.
- No conversion of legacy User records into Person subjects.

## Adapter obligations before production use

1. Implement both repository ports with tenant-safe access checks and atomic optimistic locking.
2. Ensure profile data is stored against canonical subject IDs and that subject type/existence is validated.
3. Persist profile writes and durable outbox events in one transaction when events are introduced.
4. Map stale revision failures to a stable application conflict result without leaking profile data.
5. Add adapter integration tests for PostgreSQL constraints, tenant isolation, concurrent updates and transaction rollback.

## Verification

No Maven build or test command was run while authoring this milestone. The PR CI result is the authoritative compile/test signal. This increment is an application contract, not a production-ready persistence implementation.
