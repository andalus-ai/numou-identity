package tech.kayys.numou.identity.domain.subject;

import java.util.Objects;

/**
 * Minimal cross-capability reference to a canonical person or organization.
 *
 * <p>This value carries identity and type only. It is not an authentication
 * assertion, tenant-membership grant, role assignment, or authorization
 * decision.</p>
 */
public record SubjectReference(SubjectId subjectId, SubjectType subjectType) {

    public SubjectReference {
        Objects.requireNonNull(subjectId, "subjectId must not be null");
        Objects.requireNonNull(subjectType, "subjectType must not be null");
    }

    public static SubjectReference person(SubjectId subjectId) {
        return new SubjectReference(subjectId, SubjectType.PERSON);
    }

    public static SubjectReference organization(SubjectId subjectId) {
        return new SubjectReference(subjectId, SubjectType.ORGANIZATION);
    }
}
