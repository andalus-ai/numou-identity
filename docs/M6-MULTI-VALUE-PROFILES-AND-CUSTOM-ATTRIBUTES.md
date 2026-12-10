# M6 — Multi-value Profiles and Custom Attributes

## Multiple contacts
A person may hold multiple email and phone contact points. Each point has:
- contact type and normalized coordinate;
- purpose (`PERSONAL`, `WORK`, `BILLING`, `SHIPPING`, `EMERGENCY`, `OTHER`);
- optional human-readable label;
- verification state and primary flag.

A primary contact is unique within a contact type + purpose pair. The same normalized contact coordinate is not duplicated on one person, even if a caller attempts to assign it another purpose. Contact purposes are descriptive routing metadata, not authorization.

## Multiple addresses
A person may hold multiple postal addresses, including separate home, work, billing, shipping, and registered addresses. Address entries support a purpose, optional label, and primary flag. At most one primary address is allowed per purpose. Postal-code requirements remain country-specific and optional in the portable domain model.

The current model permits the same postal coordinates to be recorded for different purposes (for example, a home address also used for shipping).

## Custom attributes
`ProfileAttribute` provides a small typed extension contract:
- capability namespace and kebab-case key;
- scalar type: `TEXT`, `DECIMAL`, `BOOLEAN`, `DATE`, or `INSTANT`;
- canonical string representation of the typed value;
- positive schema version.

The aggregate permits one value per namespace/key; `putAttribute` replaces that value. Namespaces are capability-owned (for example, `workforce`, `crm`, or `commerce`). The Identity team does not define the meaning, validation policy, or lifecycle of those capability-owned fields.

This is deliberately **not** an unrestricted JSON blob or a universal custom-field schema engine. Do not store credentials, tokens, verification challenges, secrets, or high-risk data in these attributes. Structured or frequently queried business data should remain in its owning capability's model. Attribute definitions, migration rules, access policy, indexing, and retention must be owned by the namespace's capability.

## Compatibility and limits
- Existing M5 four-argument `ContactPoint` and five-argument `PostalAddress` constructors remain available and default purpose to `OTHER`.
- Existing M5 `PersonProfile.reconstitute` overload remains available.
- This milestone is domain-only. It does not add persistence schema, HTTP/API DTOs, application use cases, tenant-specific attribute overlays, or cross-subject uniqueness enforcement.
- The current custom attribute collection is attached to `PersonProfile`. Organization profile extensions should use the same contract when an organization-profile aggregate is introduced.
- Production persistence must enforce uniqueness and transactional consistency; aggregate-local checks alone cannot protect against concurrent writers.

## Follow-up
M7 should add application ports/use cases and persistence mappings for contact/address/profile attributes, with transactional tests, optimistic concurrency, and namespace-aware authorization delegated to the owning capability.
