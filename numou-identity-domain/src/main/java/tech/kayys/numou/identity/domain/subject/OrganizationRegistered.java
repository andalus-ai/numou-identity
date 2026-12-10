package tech.kayys.numou.identity.domain.subject;

import java.time.Instant;
import java.util.UUID;
import tech.kayys.numou.foundation.domain.event.DomainEvent;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;

public record OrganizationRegistered(UUID eventId, Instant occurredAt, SubjectId subjectId,
                                     DisplayName legalName, String jurisdictionCountryCode)
        implements DomainEvent {
    @Override public String eventType() { return "identity.organization.registered"; }
}
