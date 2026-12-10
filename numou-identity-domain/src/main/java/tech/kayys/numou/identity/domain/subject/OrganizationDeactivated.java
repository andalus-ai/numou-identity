package tech.kayys.numou.identity.domain.subject;

import java.time.Instant;
import java.util.UUID;
import tech.kayys.numou.foundation.domain.event.DomainEvent;

public record OrganizationDeactivated(UUID eventId, Instant occurredAt, SubjectId subjectId,
                                      String reason) implements DomainEvent {
    @Override public String eventType() { return "identity.organization.deactivated"; }
}
