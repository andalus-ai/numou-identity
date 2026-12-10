package tech.kayys.numou.identity.domain.profile;

/** Intended use of a contact coordinate; not an authorization boundary. */
public enum ContactPurpose {
    PERSONAL,
    WORK,
    BILLING,
    SHIPPING,
    EMERGENCY,
    OTHER
}
