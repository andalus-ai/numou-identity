package tech.kayys.numou.identity.contract.subject;

import java.util.Objects;
import java.util.UUID;

/**
 * Stable, minimal reference to a canonical Identity subject.
 *
 * <p>This contract identifies a Person or Organization only. It does not
 * establish authentication, principal ownership, tenant membership,
 * representation authority, roles, or permission to access the subject.
 *
 * <p>The subject type is a stable lower-case wire code, not an enum ordinal
 * or Java class name. Contract/schema versions belong to the enclosing
 * message or API envelope, not to this identifier.
 */
public record CanonicalSubjectReference(UUID subjectId, String subjectType) {

    public static final String PERSON = "person";
    public static final String ORGANIZATION = "organization";

    public CanonicalSubjectReference {
        Objects.requireNonNull(subjectId, "subjectId cannot be null");
        Objects.requireNonNull(subjectType, "subjectType cannot be null");
        if (!PERSON.equals(subjectType) && !ORGANIZATION.equals(subjectType)) {
            throw new IllegalArgumentException("Unsupported canonical subject type: " + subjectType);
        }
    }

    public static CanonicalSubjectReference person(UUID subjectId) {
        return new CanonicalSubjectReference(subjectId, PERSON);
    }

    public static CanonicalSubjectReference organization(UUID subjectId) {
        return new CanonicalSubjectReference(subjectId, ORGANIZATION);
    }
}
