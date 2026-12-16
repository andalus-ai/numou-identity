package tech.kayys.numou.identity.application.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class VersionedProfileTest {
    @Test
    void acceptsNonNegativeRevision() {
        Object profile = new Object();
        assertEquals(0, new VersionedProfile<>(profile, 0).version());
        assertEquals(7, new VersionedProfile<>(profile, 7).version());
    }

    @Test
    void rejectsNegativeRevision() {
        assertThrows(IllegalArgumentException.class,
                () -> new VersionedProfile<>(new Object(), -1));
    }

    @Test
    void rejectsNullAggregate() {
        assertThrows(NullPointerException.class,
                () -> new VersionedProfile<>(null, 0));
    }
}
