package tech.kayys.numou.identity.domain.profile;

import java.util.Locale;
import java.util.Objects;
import tech.kayys.numou.foundation.domain.valueobject.ValueObject;

/** Canonical contact coordinate. Normalization does not prove ownership. */
public record ContactPoint(
        ContactPointType type,
        String value,
        ContactPointVerificationStatus verificationStatus,
        boolean primary,
        ContactPurpose purpose,
        String label) implements ValueObject {

    /** M5 source-compatible constructor; new contacts default to OTHER purpose. */
    public ContactPoint(ContactPointType type, String value,
                        ContactPointVerificationStatus verificationStatus, boolean primary) {
        this(type, value, verificationStatus, primary, ContactPurpose.OTHER, null);
    }

    public ContactPoint {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(value, "value must not be null");
        Objects.requireNonNull(verificationStatus, "verificationStatus must not be null");
        Objects.requireNonNull(purpose, "purpose must not be null");
        value = normalize(type, value);
        label = optionalText(label);
        if (label != null && label.length() > 80) throw new IllegalArgumentException("label exceeds 80 characters");
    }

    public static ContactPoint email(String value) {
        return new ContactPoint(ContactPointType.EMAIL, value,
                ContactPointVerificationStatus.UNVERIFIED, false, ContactPurpose.OTHER, null);
    }

    public static ContactPoint phone(String value) {
        return new ContactPoint(ContactPointType.PHONE, value,
                ContactPointVerificationStatus.UNVERIFIED, false, ContactPurpose.OTHER, null);
    }

    public ContactPoint withVerificationStatus(ContactPointVerificationStatus status) {
        return new ContactPoint(type, value, status, primary, purpose, label);
    }

    public ContactPoint asPrimary(boolean isPrimary) {
        return new ContactPoint(type, value, verificationStatus, isPrimary, purpose, label);
    }

    private static String normalize(ContactPointType type, String raw) {
        String candidate = raw.trim();
        if (candidate.isEmpty()) throw new IllegalArgumentException("contact value must not be blank");
        if (type == ContactPointType.EMAIL) {
            candidate = candidate.toLowerCase(Locale.ROOT);
            if (!candidate.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalArgumentException("invalid email contact point");
            }
            return candidate;
        }
        if (!candidate.matches("^\\+[1-9][0-9]{1,14}$")) {
            throw new IllegalArgumentException("phone contact point must use E.164 format");
        }
        return candidate;
    }

    private static String optionalText(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
