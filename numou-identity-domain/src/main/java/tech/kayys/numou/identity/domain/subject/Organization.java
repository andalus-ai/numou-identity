package tech.kayys.numou.identity.domain.subject;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;

/** Canonical legal-organization identity; excludes tenant and business memberships. */
public final class Organization extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId subjectId;
    private final String jurisdictionCountryCode;
    private final Optional<OrganizationRegistrationIdentifier> registrationIdentifier;
    private DisplayName legalName;
    private SubjectStatus status;

    private Organization(SubjectId subjectId, DisplayName legalName, String countryCode,
                         Optional<OrganizationRegistrationIdentifier> registrationIdentifier,
                         SubjectStatus status) {
        super(Objects.requireNonNull(subjectId, "subjectId must not be null"));
        this.subjectId = subjectId;
        this.legalName = Objects.requireNonNull(legalName, "legalName must not be null");
        this.jurisdictionCountryCode = normalizeCountryCode(countryCode);
        this.registrationIdentifier = Objects.requireNonNull(registrationIdentifier,
                "registrationIdentifier must not be null");
        registrationIdentifier.ifPresent(identifier -> {
            if (!this.jurisdictionCountryCode.equals(identifier.jurisdictionCountryCode())) {
                throw new IllegalArgumentException("registration jurisdiction must match organization jurisdiction");
            }
        });
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public static Organization register(SubjectId id, DisplayName legalName, String countryCode,
                                         Optional<OrganizationRegistrationIdentifier> registrationIdentifier,
                                         Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Organization organization = new Organization(id, legalName, countryCode,
                registrationIdentifier, SubjectStatus.ACTIVE);
        organization.raise(new OrganizationRegistered(UUID.randomUUID(), occurredAt, id,
                legalName, organization.jurisdictionCountryCode));
        return organization;
    }

    public static Organization reconstitute(SubjectId id, DisplayName legalName, String countryCode,
                                             Optional<OrganizationRegistrationIdentifier> registrationIdentifier,
                                             SubjectStatus status) {
        return new Organization(id, legalName, countryCode, registrationIdentifier, status);
    }

    public void changeLegalName(DisplayName newName, Instant occurredAt) {
        Objects.requireNonNull(newName, "newName must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        ensureActive();
        if (legalName.equals(newName)) return;
        DisplayName previous = legalName;
        legalName = newName;
        raise(new OrganizationNameChanged(UUID.randomUUID(), occurredAt, subjectId, previous, newName));
    }

    public void deactivate(String reason, Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        ensureActive();
        Objects.requireNonNull(reason, "reason must not be null");
        String normalizedReason = reason.trim();
        if (normalizedReason.isEmpty()) throw new IllegalArgumentException("reason must not be blank");
        status = SubjectStatus.DEACTIVATED;
        raise(new OrganizationDeactivated(UUID.randomUUID(), occurredAt, subjectId, normalizedReason));
    }

    private void ensureActive() {
        if (status != SubjectStatus.ACTIVE) throw new IllegalStateException("Organization is deactivated");
    }

    private static String normalizeCountryCode(String countryCode) {
        Objects.requireNonNull(countryCode, "countryCode must not be null");
        String value = countryCode.trim().toUpperCase(java.util.Locale.ROOT);
        if (!value.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("countryCode must be an ISO 3166-1 alpha-2 code");
        }
        return value;
    }

    @Override public SubjectId id() { return subjectId; }
    public SubjectReference reference() { return SubjectReference.organization(subjectId); }
    public SubjectType subjectType() { return SubjectType.ORGANIZATION; }
    public DisplayName legalName() { return legalName; }
    public String jurisdictionCountryCode() { return jurisdictionCountryCode; }
    public Optional<OrganizationRegistrationIdentifier> registrationIdentifier() { return registrationIdentifier; }
    public SubjectStatus status() { return status; }
    public boolean isActive() { return status == SubjectStatus.ACTIVE; }
}
