package tech.kayys.numou.identity.application.profile;

/** Raised when a profile update is based on a stale persisted revision. */
public final class ProfileConcurrencyException extends RuntimeException {
    public ProfileConcurrencyException(String profileType, String subjectId, long expectedVersion) {
        super("Concurrent " + profileType + " profile update for subject " + subjectId
                + "; expected revision " + expectedVersion);
    }
}
