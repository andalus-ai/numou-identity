package tech.kayys.numou.identity.domain.subject;

import tech.kayys.numou.foundation.domain.identifier.DomainId;
import java.util.Objects;
import java.util.UUID;

/** Opaque, stable identifier for a canonical Identity subject. */
public record SubjectId(UUID value) implements DomainId<UUID> {
    public SubjectId {
        Objects.requireNonNull(value, "value must not be null");
    }
    public static SubjectId create() { return new SubjectId(UUID.randomUUID()); }
    public static SubjectId of(UUID value) { return new SubjectId(value); }
    @Override public String toString() { return value.toString(); }
}
