package tech.kayys.numou.identity.domain.subject;

/** Stable wire types for canonical subjects. */
public enum SubjectType {
    PERSON("person"),
    ORGANIZATION("organization");

    private final String code;
    SubjectType(String code) { this.code = code; }
    public String code() { return code; }
}
