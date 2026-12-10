package tech.kayys.numou.identity.domain.profile;

import java.util.Locale;
import java.util.Objects;
import tech.kayys.numou.foundation.domain.valueobject.ValueObject;

/** Opaque external subject mapping; intentionally contains no tokens or secrets. */
public record ExternalIdentityLink(String providerKey, String externalSubject) implements ValueObject {
    public ExternalIdentityLink {
        Objects.requireNonNull(providerKey, "providerKey must not be null");
        Objects.requireNonNull(externalSubject, "externalSubject must not be null");
        providerKey = providerKey.trim().toLowerCase(Locale.ROOT);
        externalSubject = externalSubject.trim();
        if (!providerKey.matches("[a-z0-9][a-z0-9._-]{1,63}")) {
            throw new IllegalArgumentException("providerKey must be a stable provider slug");
        }
        if (externalSubject.isBlank() || externalSubject.length() > 512) {
            throw new IllegalArgumentException("externalSubject must contain 1..512 characters");
        }
    }
}
