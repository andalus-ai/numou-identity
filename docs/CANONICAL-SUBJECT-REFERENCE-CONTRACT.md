# Canonical subject reference contract

## Purpose
`numou-identity-contract` is a small, framework-free artifact for passing references to canonical Identity subjects across capability boundaries. It deliberately does not publish Identity aggregates, profile models, repositories, or application services.

## Contract
`CanonicalSubjectReference` contains:
- `subjectId`: opaque UUID owned by Identity;
- `subjectType`: stable lower-case wire code, currently `person` or `organization`.

The contract rejects null identifiers and unknown type codes. It does not silently normalize case or accept arbitrary future values. Adding a new subject kind requires an explicit compatibility review and a contract release.

The schema/contract version belongs in the enclosing API or event envelope. It is not part of the subject identifier.

## Security and tenancy semantics
A canonical subject reference is not:
- a Security PrincipalId or credential subject;
- an OIDC issuer/subject pair;
- a tenant membership or tenant actor reference;
- proof of authentication, representation authority, role, or authorization.

No consumer may infer equivalence from matching UUIDs, email, phone, username, handle, or OIDC claims. A principal-to-subject binding remains a separate Security-owned lifecycle and persistence concern.

## Dependency rules
- This artifact has no runtime dependency on Foundation, Security, Tenancy, Quarkus, persistence, or business capabilities.
- Identity domain retains its existing `SubjectReference` value object and maps explicitly at its boundary; this contract does not force the domain to depend on a published DTO.
- Security SPI may depend on this artifact after publication; Security domain must not depend on Identity domain.
- Core/Tenancy membership semantics remain separately owned and must not be changed by this contract.

## Compatibility
The current type set is intentionally closed. Consumers must reject unknown subject types rather than reinterpret them. Future additions are additive only when all consumers can safely handle them; otherwise publish a new contract version and explicit migration window.

## Verification
Unit tests cover stable wire codes, null/unknown rejection and Person/Organization distinction. This proposal does not add serialization framework dependencies or claim a package has been published.
