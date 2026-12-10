# M3 — Stable subject identity contract

**Status:** contract implemented in the domain module; persistence and consumer migration are not included.

## Contract

The public domain contract is in
`tech.kayys.numou.identity.domain.subject`:

- `SubjectId`: opaque UUID value object. New IDs are generated once and must never be reassigned.
- `SubjectType`: `person` or `organization`, with explicit stable wire codes.
- `SubjectReference`: the pair of subject ID and subject type, with convenience factories for each supported kind.

Example:

```java
SubjectId subjectId = SubjectId.create();
SubjectReference person = SubjectReference.person(subjectId);
SubjectReference organization = SubjectReference.organization(subjectId);
```

The two references above are illustrative alternatives, not two valid classifications for the same persisted subject. A persisted subject has exactly one immutable type; the aggregate/persistence invariant that enforces this is a later implementation gate.

## Security and tenancy semantics

A subject reference is identification data only. It does not establish:

- that an actor has authenticated;
- that a subject belongs to a tenant;
- that a subject has a role or permission;
- that a caller may read or mutate the subject.

Security remains responsible for authentication and authorization. Core/Tenancy remains responsible for tenant membership and tenant context. Consumers must obtain those facts from the owning capability and must not infer them from this value.

## Compatibility rules

1. Never recycle a `SubjectId` after deletion, merge, or deactivation.
2. Never change the meaning or wire code of `PERSON` or `ORGANIZATION`.
3. Add new subject types only through an explicitly versioned compatibility review.
4. Keep this contract free of JPA, Quarkus, Security SPI, tenant membership, and business-capability types.
5. Do not expose persistence entities as API/event contracts.
6. Existing `UserId` values must be mapped through an explicit migration/compatibility adapter; do not silently reinterpret or regenerate existing IDs.

## Deliberate non-goals

This milestone does not replace the existing User aggregate, add person/organization persistence, change database migrations, move credential or membership ownership, or publish a remote API/event schema. Those changes require source-to-target reconciliation and coordinated compatibility tests with Security and Core/Tenancy.

## Verification

The domain module includes focused JUnit tests for UUID identity, null rejection, subject type distinction, and stable type codes. These tests are authored but have not been executed in a clean Maven build. The repository's parent/BOM/Foundation package resolution and adapter dependency graph remain unverified.
