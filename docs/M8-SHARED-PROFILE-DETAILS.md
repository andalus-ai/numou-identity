# M8 — Shared Profile Details

## What changed
PersonProfile and OrganizationProfile now delegate their shared profile state and invariants to the package-private `ProfileDetails` component. The component owns the four common collections: normalized contact points, postal addresses, opaque external identity links, and typed/versioned capability-namespaced attributes.

Both aggregate roots retain their own subject identity and public API. Existing PersonProfile factory overloads and public mutation/accessor methods remain available. OrganizationProfile retains its M7 public API.

## Centralized invariants
A single implementation now enforces:
- no duplicate contact coordinate for the same contact type within one profile;
- at most one primary contact for a contact type + purpose;
- no duplicate address value and at most one primary address per purpose;
- no duplicate provider + external-subject pair;
- one custom attribute per namespace + key, with replacement semantics;
- verification updates only an already-owned contact;
- immutable snapshots from collection accessors.

The helper is intentionally package-private and is not a shared aggregate, repository, or cross-subject uniqueness service. Each PersonProfile and OrganizationProfile owns its own instance. Database constraints are still required for concurrent/cross-record uniqueness.

## Boundaries
No framework, persistence, transport, Security, or Tenancy dependency is added to the domain. Verification proof and namespace-specific schema/access policy remain owned by Security and the respective capability.

## Deferred
This milestone does not introduce application commands, repository ports, persistence mappings, migrations, or API resources. The current repository's application layer contains legacy User/security/tenant-oriented use cases, so profile application contracts should be designed after source-to-target ownership reconciliation rather than extending those legacy paths blindly.

## Verification
Unit tests cover the PersonProfile and OrganizationProfile public contracts and remain the acceptance suite for this refactor. Run the identity domain tests and full Maven reactor verification in an environment with the shared Numou parent, BOM, and Foundation artifacts configured.
