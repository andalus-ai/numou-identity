package tech.kayys.numou.identity.contract.subject;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class CanonicalSubjectReferenceTest {

    @Test
    void preservesStableWireCodesAndOpaqueIdentifier() {
        UUID id = UUID.randomUUID();

        assertEquals(new CanonicalSubjectReference(id, "person"),
                CanonicalSubjectReference.person(id));
        assertEquals("person", CanonicalSubjectReference.person(id).subjectType());
        assertEquals("organization", CanonicalSubjectReference.organization(id).subjectType());
        assertEquals(id, CanonicalSubjectReference.organization(id).subjectId());
    }

    @Test
    void rejectsNullAndUnknownSubjectTypes() {
        UUID id = UUID.randomUUID();

        assertThrows(NullPointerException.class, () -> new CanonicalSubjectReference(null, "person"));
        assertThrows(NullPointerException.class, () -> new CanonicalSubjectReference(id, null));
        assertThrows(IllegalArgumentException.class, () -> new CanonicalSubjectReference(id, "PERSON"));
        assertThrows(IllegalArgumentException.class, () -> new CanonicalSubjectReference(id, "service"));
        assertThrows(IllegalArgumentException.class, () -> new CanonicalSubjectReference(id, ""));
    }

    @Test
    void doesNotConflatePersonAndOrganizationReferences() {
        UUID id = UUID.randomUUID();

        assertNotEquals(
                CanonicalSubjectReference.person(id),
                CanonicalSubjectReference.organization(id));
    }
}
