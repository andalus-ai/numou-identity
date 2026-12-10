package tech.kayys.numou.identity.domain.subject;

import java.util.Objects;
import java.util.UUID;

/**
 * Opaque, stable identifier for a canonical Identity subject.
 *
 * <p>The identifier is deliberately independent of authentication credentials,
 * tenant membership, and authorization state. Once issued, it must never be
 * reassigned to another subject.</p>
 */
public record SubjectId(UUID value) {

    public SubjectId {
        Objects.requireNonNull(value, "value must not be null");
    }

    /** Creates a new identifier for a newly-created subject. */
    public static SubjectId create() {
        return new SubjectId(UUID.randomUUID());
    }

    /** Reconstitutes an identifier received from a trusted persistence/API boundary. */
    public static SubjectId of(UUID value) {
        return new SubjectId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
