package tech.kayys.numou.identity.domain.subject;

import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SubjectReferenceTest {
    @Test void createsAndReconstitutesOpaqueIdentifier() {
        SubjectId id = SubjectId.create();
        assertEquals(id, SubjectId.of(id.value()));
        assertEquals(id.value(), UUID.fromString(id.toString()));
        assertNotEquals(id, SubjectId.create());
    }
    @Test void rejectsNullIdentifierAndReferenceParts() {
        assertThrows(NullPointerException.class, () -> new SubjectId(null));
        SubjectId id = SubjectId.create();
        assertThrows(NullPointerException.class, () -> new SubjectReference(null, SubjectType.PERSON));
        assertThrows(NullPointerException.class, () -> new SubjectReference(id, null));
    }
    @Test void personAndOrganizationAreDifferentReferenceTypes() {
        SubjectId id = SubjectId.create();
        assertNotEquals(SubjectReference.person(id), SubjectReference.organization(id));
        assertEquals("person", SubjectType.PERSON.code());
        assertEquals("organization", SubjectType.ORGANIZATION.code());
    }
}
