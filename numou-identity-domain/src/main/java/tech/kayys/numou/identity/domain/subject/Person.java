package tech.kayys.numou.identity.domain.subject;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;

/** Canonical person identity; excludes credentials and business relationships. */
public final class Person extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId subjectId;
    private DisplayName legalName;
    private SubjectStatus status;

    private Person(SubjectId subjectId, DisplayName legalName, SubjectStatus status) {
        super(Objects.requireNonNull(subjectId, "subjectId must not be null"));
        this.subjectId = subjectId;
        this.legalName = Objects.requireNonNull(legalName, "legalName must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public static Person register(SubjectId id, DisplayName legalName, Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Person person = new Person(id, legalName, SubjectStatus.ACTIVE);
        person.raise(new PersonRegistered(UUID.randomUUID(), occurredAt, id, legalName));
        return person;
    }

    public static Person reconstitute(SubjectId id, DisplayName legalName, SubjectStatus status) {
        return new Person(id, legalName, status);
    }

    public void changeLegalName(DisplayName newName, Instant occurredAt) {
        Objects.requireNonNull(newName, "newName must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        ensureActive();
        if (legalName.equals(newName)) return;
        DisplayName previous = legalName;
        legalName = newName;
        raise(new PersonNameChanged(UUID.randomUUID(), occurredAt, subjectId, previous, newName));
    }

    public void deactivate(String reason, Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        ensureActive();
        String normalizedReason = requireReason(reason);
        status = SubjectStatus.DEACTIVATED;
        raise(new PersonDeactivated(UUID.randomUUID(), occurredAt, subjectId, normalizedReason));
    }

    private void ensureActive() {
        if (status != SubjectStatus.ACTIVE) throw new IllegalStateException("Person is deactivated");
    }

    private static String requireReason(String reason) {
        Objects.requireNonNull(reason, "reason must not be null");
        String value = reason.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("reason must not be blank");
        return value;
    }

    @Override public SubjectId id() { return subjectId; }
    public SubjectReference reference() { return SubjectReference.person(subjectId); }
    public SubjectType subjectType() { return SubjectType.PERSON; }
    public DisplayName legalName() { return legalName; }
    public SubjectStatus status() { return status; }
    public boolean isActive() { return status == SubjectStatus.ACTIVE; }
}
