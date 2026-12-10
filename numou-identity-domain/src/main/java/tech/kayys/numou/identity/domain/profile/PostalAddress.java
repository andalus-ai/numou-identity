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
        String countryCode,
        AddressPurpose purpose,
        String label,
        boolean primary) implements ValueObject {

    /** M5 source-compatible constructor. */
    public PostalAddress(List<String> addressLines, String locality, String administrativeArea,
                         String postalCode, String countryCode) {
        this(addressLines, locality, administrativeArea, postalCode, countryCode,
                AddressPurpose.OTHER, null, false);
    }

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
        Objects.requireNonNull(purpose, "purpose must not be null");
        label = optionalText(label);
        if (label != null && label.length() > 80) throw new IllegalArgumentException("label exceeds 80 characters");
    }

    private static String optionalText(String value) {
        return value == null ? null : value.trim().isEmpty() ? null : value.trim();
    }
}
