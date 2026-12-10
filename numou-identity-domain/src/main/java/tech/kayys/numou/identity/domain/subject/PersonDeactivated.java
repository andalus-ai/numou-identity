package tech.kayys.numou.identity.domain.subject;

import java.time.Instant;
import java.util.UUID;
import tech.kayys.numou.foundation.domain.event.DomainEvent;

public record PersonDeactivated(UUID eventId, Instant occurredAt, SubjectId subjectId,
                                String reason) implements DomainEvent {
    @Override public String eventType() { return "identity.person.deactivated"; }
}
