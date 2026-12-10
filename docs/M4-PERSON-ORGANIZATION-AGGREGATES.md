# M4 — Person and Organization aggregates

**Status:** additive domain implementation; persistence and application integration remain deferred.

## Implemented model

Both aggregates use the M3 `SubjectId` and extend the shared `AbstractAggregateRoot`, so lifecycle events follow the Foundation domain-event convention.

### Person

- Immutable `SubjectId` and `PERSON` subject type.
- Canonical legal/display name using the existing `DisplayName` value object.
- `ACTIVE` / `DEACTIVATED` lifecycle.
- Register, rename, deactivate, and reconstitute operations.
- Emits `identity.person.registered`, `identity.person.name-changed`, and `identity.person.deactivated`.

### Organization

- Immutable `SubjectId` and `ORGANIZATION` subject type.
- Canonical legal name and ISO 3166-1 alpha-2 jurisdiction code.
- Optional `OrganizationRegistrationIdentifier` containing jurisdiction, issuing authority code, and opaque registry value.
- Registration identifier jurisdiction must match the organization's jurisdiction.
- Register, rename, deactivate, and reconstitute operations.
- Emits `identity.organization.registered`, `identity.organization.name-changed`, and `identity.organization.deactivated`.

## Validation boundary

The registration identifier deliberately validates only portable structure and jurisdiction consistency. It does not pretend to validate country-specific legal registration formats. Country-specific verification belongs in jurisdiction-aware adapters or future validation policies backed by authoritative registries.

## Invariants

- Subject ID and subject type are fixed at aggregate creation.
- Reconstitution does not emit creation events.
- Repeating a name change with the same name is a no-op.
- Deactivated subjects cannot be renamed or deactivated again.
- A subject reference contains no credential, membership, role, or permission state.
- Person and Organization are identity records, not customer, employee, supplier, merchant, or tenant membership aggregates.

## Compatibility and deferred work

The existing `User` aggregate and `UserId` remain unchanged. No existing database migration is edited and no persistence mapping is introduced in this milestone. Existing User records must be mapped to canonical Person subjects only through an explicit, collision-safe migration plan. Authentication credentials remain a Security ownership concern.

## Verification

JUnit coverage is added for lifecycle events, idempotent rename, deactivation guards, reconstitution, subject type references, and organization jurisdiction consistency. The tests have not been executed in CI or a clean Maven reactor in this milestone.
