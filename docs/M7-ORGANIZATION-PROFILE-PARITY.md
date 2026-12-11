# M7 — Organization Profile Parity

## Scope
Adds an organization-owned profile aggregate keyed by the canonical organization `SubjectId`. It supports the same profile primitives introduced for people in M5/M6:

- multiple normalized email/phone contact points with purpose, label, verification state, and primary selection;
- multiple postal addresses with purpose, label, optional postal code, and purpose-scoped primary selection;
- opaque external identity references (provider key + external subject only);
- typed, versioned, capability-namespaced scalar attributes.

## Ownership and security
The profile is separate from the `Organization` legal identity aggregate. Legal name, jurisdiction, registration identifier, and lifecycle remain in `Organization`. Tenant membership, organization-user relationships, employee/worker roles, customer/supplier/merchant records, credentials, tokens, verification challenges, and authorization remain outside Identity Profile.

Verification state may be changed only after an authoritative Security result. This domain method records a result; it does not initiate or validate a challenge. Namespace owners remain responsible for attribute schemas, validation policy, access policy, migration, indexing, and retention.

## Invariants
- Contact coordinates are unique per organization and contact type.
- At most one primary contact exists per contact type + purpose.
- At most one primary address exists per purpose.
- External provider + subject pairs are unique within an organization.
- Attribute namespace + key pairs are unique; writes replace an existing key.
- Collection accessors return immutable snapshots; reconstitution validates all invariants and emits no new events.

## Compatibility and limitations
This is additive and does not change the PersonProfile API or Organization aggregate constructors. It is domain-only: no persistence mappings, database constraints, HTTP DTOs, application use cases, or cross-subject uniqueness checks are introduced. Persistence and concurrency controls remain a subsequent milestone after schema and migration inventory reconciliation.

## Follow-up
Extract shared profile-detail invariant logic before expanding profile behavior further, then add application ports/use cases and persistence mappings with transactional uniqueness and optimistic-concurrency tests.
