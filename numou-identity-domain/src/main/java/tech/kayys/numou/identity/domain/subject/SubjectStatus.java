package tech.kayys.numou.identity.domain.subject;

/** Lifecycle of a canonical identity subject, independent of login state. */
public enum SubjectStatus {
    ACTIVE,
    DEACTIVATED
}
