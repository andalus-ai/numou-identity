package tech.kayys.numou.identity.domain.subject;

import java.util.Locale;
import java.util.Objects;

/**
 * Opaque legal registration reference. Country-specific format validation
 * belongs in jurisdiction adapters, not this portable domain value object.
 */
public record OrganizationRegistrationIdentifier(
        String jurisdictionCountryCode, String authorityCode, String value) {
    public OrganizationRegistrationIdentifier {
        Objects.requireNonNull(jurisdictionCountryCode, "jurisdictionCountryCode must not be null");
        Objects.requireNonNull(authorityCode, "authorityCode must not be null");
        Objects.requireNonNull(value, "value must not be null");
        jurisdictionCountryCode = jurisdictionCountryCode.trim().toUpperCase(Locale.ROOT);
        authorityCode = authorityCode.trim();
        value = value.trim();
        if (!jurisdictionCountryCode.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("jurisdictionCountryCode must be an ISO 3166-1 alpha-2 code");
        }
        if (authorityCode.isBlank()) throw new IllegalArgumentException("authorityCode must not be blank");
        if (value.isBlank()) throw new IllegalArgumentException("registration value must not be blank");
    }
}
