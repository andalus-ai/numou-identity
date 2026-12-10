package tech.kayys.numou.identity.domain.subject;

/**
 * Canonical kinds of subjects managed by Identity.
 *
 * <p>Values are explicit wire codes. Add new values compatibly; never change
 * the meaning or code of an existing value.</p>
 */
public enum SubjectType {
    PERSON("person"),
    ORGANIZATION("organization");

    private final String code;

    SubjectType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
