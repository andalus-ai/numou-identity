package tech.kayys.numou.identity.domain.profile;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import tech.kayys.numou.foundation.domain.valueobject.ValueObject;

/** Country-aware postal address without universal postal-code assumptions. */
public record PostalAddress(
        List<String> addressLines,
        String locality,
        String administrativeArea,
        String postalCode,
        String countryCode) implements ValueObject {

    public PostalAddress {
        Objects.requireNonNull(addressLines, "addressLines must not be null");
        addressLines = addressLines.stream()
                .map(line -> Objects.requireNonNull(line, "address line must not be null").trim())
                .filter(line -> !line.isEmpty())
                .toList();
        if (addressLines.isEmpty()) throw new IllegalArgumentException("at least one address line is required");
        if (addressLines.size() > 5) throw new IllegalArgumentException("at most five address lines are supported");
        locality = optionalText(locality);
        administrativeArea = optionalText(administrativeArea);
        postalCode = optionalText(postalCode);
        Objects.requireNonNull(countryCode, "countryCode must not be null");
        countryCode = countryCode.trim().toUpperCase(Locale.ROOT);
        if (!countryCode.matches("[A-Z]{2}")) {
            throw new IllegalArgumentException("countryCode must be ISO 3166-1 alpha-2");
        }
    }

    private static String optionalText(String value) {
        return value == null ? null : value.trim().isEmpty() ? null : value.trim();
    }
}
