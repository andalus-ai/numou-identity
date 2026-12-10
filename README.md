# Numou Identity

Identity is the canonical identity capability for the Numou platform.

**Implementation status:** an initial three-module implementation snapshot is present. It is not yet accepted as an independently releasable capability: source-to-target reconciliation, ownership separation, a clean Maven build, and consumer contract verification remain required.

## Capability ownership

Identity owns canonical subject identity and lifecycle, including stable subject references and identity-owned profile/contact/address and external-identity-link records.

Identity does **not** own:

- Authentication, credential verification and lifecycle, MFA, sessions, federation security, authorization policy evaluation, or security audit. These belong to **Numou Security**.
- Tenant lifecycle, tenant membership, provisioning, tenant discovery, or tenant-isolation context. These belong to **Numou Core / Tenancy**.
- Customer, employee/worker, supplier, merchant, or driver lifecycle. Those belong to their respective business capabilities and reference canonical Identity subjects.

A user/principal identifier is not proof of authentication, tenant membership, or authorization. Membership is not an implicit role grant. Cross-capability calls must use published contracts; consumers must not depend on Identity persistence entities or tables.

See [the M1 extraction inventory](docs/M1-IDENTITY-EXTRACTION-INVENTORY.md) and the current [ownership and build alignment milestone](docs/M2-IDENTITY-BOUNDARY-AND-BUILD-ALIGNMENT.md) before changing capability boundaries.

## Current modules

| Module | Responsibility |
|---|---|
| `numou-identity-domain` | Identity domain model and invariants |
| `numou-identity-application` | Identity use cases and public application ports |
| `numou-identity-adapter` | Runtime, persistence, messaging and inbound adapters |

The current implementation snapshot still contains mixed Security and Core Tenancy concerns. Their presence is a migration finding, not a declaration that those concerns are Identity-owned. Do not expand those areas or add new dependencies on their internal implementation.

## Build and packaging

The reactor inherits the neutral `tech.kayys.numou:numou-parent` and imports the shared `tech.kayys.numou:numou-bom`. Both are resolved from the Core GitHub Packages repository.

Configure Maven credentials and an active repository profile as described in the [Numou Security build guide](https://github.com/andalus-ai/numou-security# Maven) (use the Maven settings example in that repository; never commit credentials).

The intended verification command is:

```bash
mvn -B -ntp verify
```

A successful local or clean-room build has **not** yet been verified for this repository. Do not treat this command or the POM alignment as evidence that the parent, BOM, Foundation artifacts, Quarkus dependencies, or Security contracts resolve.

## Migration acceptance

Before release:

1. Reconcile every transferred source path against the source-to-target manifest.
2. Move authentication/authorization and tenant-membership ownership behind Security and Core Tenancy contracts.
3. Preserve stable subject identifiers and document API/event compatibility.
4. Verify migrations, transaction boundaries, idempotency and durable event publication.
5. Run domain, application, adapter, database and consumer contract tests in a clean environment.
6. Publish versioned artifacts only after independent build and consumer verification.

The source monorepo remains the compatibility reference until these gates pass.
