package tech.kayys.numou.identity.application.profile;

import java.util.Objects;

/** Persisted aggregate snapshot with its storage revision for optimistic concurrency. */
public record VersionedProfile<T>(T profile, long version) {
    public VersionedProfile {
        Objects.requireNonNull(profile, "profile must not be null");
        if (version < 0) throw new IllegalArgumentException("version must not be negative");
    }
}
