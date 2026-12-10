package tech.kayys.numou.identity.domain.subject;

import java.util.Objects;

/**
 * Minimal cross-capability identity reference. It is not authentication,
 * tenant membership, role assignment, or an authorization decision.
 */
public record SubjectReference(SubjectId subjectId, SubjectType subjectType) {
    public SubjectReference {
        Objects.requireNonNull(subjectId, "subjectId must not be null");
        Objects.requireNonNull(subjectType, "subjectType must not be null");
    }
    public static SubjectReference person(SubjectId id) {
        return new SubjectReference(id, SubjectType.PERSON);
    }
    public static SubjectReference organization(SubjectId id) {
        return new SubjectReference(id, SubjectType.ORGANIZATION);
    }
}
