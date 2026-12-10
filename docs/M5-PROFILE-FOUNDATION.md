# M5 — Person Profile Foundation

## Scope
M5 introduces an additive, domain-only foundation for person-owned canonical profile data:
- email and E.164 phone contact points, with explicit verification state;
- structured postal addresses with ISO alpha-2 country context and optional postal/locality fields;
- external provider subject links that contain no credentials or tokens;
- a person-scoped profile aggregate with duplicate and primary-contact invariants.

## Ownership boundaries
Identity stores the resulting canonical contact data and verification state. Numou Security owns verification challenges, delivery, proof validation, and the authority to request a verified-state transition. The Identity domain method records a result supplied by that trusted workflow; it does not prove ownership itself.

External identity links are opaque mappings only. OAuth/OIDC tokens, client secrets, refresh tokens, and federation policy remain in Security. Customer, worker, supplier, merchant, driver, and other business-specific profile attributes remain in their owning capabilities.

## Deliberate constraints
- Email normalization is lowercase + trim; this is a practical lookup normalization, not a universal mailbox equivalence rule.
- Phone numbers are accepted only in E.164 representation. Parsing national formats belongs in an application/adapter layer with an explicit country context.
- Postal codes are optional; country-specific formatting and address validation are outside the portable domain model.
- Cross-person uniqueness cannot be enforced by one aggregate. Application/persistence work must add transactional uniqueness constraints and race-safe conflict handling before production use.
- No persistence migration is included because the existing schema and source-to-target migration inventory still require reconciliation.
- No provenance/consent ledger is claimed in this milestone. A follow-up should define source attribution, retention, lawful basis, and audit policy before adding such metadata.

## Verification
Domain tests and a clean Maven reactor build remain required. Do not treat compilation or persistence compatibility as verified until CI runs with the shared parent, BOM, and Foundation artifacts available.
