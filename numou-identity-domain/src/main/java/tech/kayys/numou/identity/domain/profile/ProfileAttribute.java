package tech.kayys.numou.identity.domain.profile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import tech.kayys.numou.foundation.domain.valueobject.ValueObject;

/**
 * A typed, versioned extension value owned by a capability namespace.
 * Values are scalar strings in canonical form; arbitrary JSON and secrets
 * are intentionally unsupported.
 */
public record ProfileAttribute(
        String namespace,
        String key,
        ProfileAttributeType type,
        String value,
        int schemaVersion) implements ValueObject {

    public ProfileAttribute {
        Objects.requireNonNull(namespace, "namespace must not be null");
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(value, "value must not be null");

        namespace = namespace.trim().toLowerCase(Locale.ROOT);
        key = key.trim().toLowerCase(Locale.ROOT);
        if (!namespace.matches("[a-z][a-z0-9]*(?:[.-][a-z0-9]+)*")) {
            throw new IllegalArgumentException("namespace must be a stable capability slug");
        }
        if (!key.matches("[a-z][a-z0-9]*(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("key must be a lowercase kebab-case identifier");
        }
        if (schemaVersion < 1) throw new IllegalArgumentException("schemaVersion must be positive");
        if (value.length() > 4096) throw new IllegalArgumentException("attribute value exceeds 4096 characters");

        value = canonicalValue(type, value);
    }

    public static ProfileAttribute text(String namespace, String key, String value, int schemaVersion) {
        return new ProfileAttribute(namespace, key, ProfileAttributeType.TEXT, value, schemaVersion);
    }

    public static ProfileAttribute decimal(String namespace, String key, String value, int schemaVersion) {
        return new ProfileAttribute(namespace, key, ProfileAttributeType.DECIMAL, value, schemaVersion);
    }

    public static ProfileAttribute bool(String namespace, String key, boolean value, int schemaVersion) {
        return new ProfileAttribute(namespace, key, ProfileAttributeType.BOOLEAN,
                Boolean.toString(value), schemaVersion);
    }

    public static ProfileAttribute date(String namespace, String key, String value, int schemaVersion) {
        return new ProfileAttribute(namespace, key, ProfileAttributeType.DATE, value, schemaVersion);
    }

    public static ProfileAttribute instant(String namespace, String key, String value, int schemaVersion) {
        return new ProfileAttribute(namespace, key, ProfileAttributeType.INSTANT, value, schemaVersion);
    }

    private static String canonicalValue(ProfileAttributeType type, String raw) {
        String candidate = raw.trim();
        if (candidate.isEmpty()) throw new IllegalArgumentException("attribute value must not be blank");
        try {
            return switch (type) {
                case TEXT -> candidate;
                case DECIMAL -> new BigDecimal(candidate).stripTrailingZeros().toPlainString();
                case BOOLEAN -> {
                    if (!candidate.equalsIgnoreCase("true") && !candidate.equalsIgnoreCase("false")) {
                        throw new IllegalArgumentException("boolean attribute must be true or false");
                    }
                    yield candidate.toLowerCase(Locale.ROOT);
                }
                case DATE -> LocalDate.parse(candidate).toString();
                case INSTANT -> Instant.parse(candidate).toString();
            };
        } catch (NumberFormatException | java.time.DateTimeException exception) {
            throw new IllegalArgumentException("attribute value does not match type " + type, exception);
        }
    }
}
