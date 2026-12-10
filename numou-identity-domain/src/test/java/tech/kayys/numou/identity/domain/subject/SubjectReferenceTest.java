package tech.kayys.numou.identity.domain.subject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SubjectReferenceTest {

    @Test
    void createsOpaqueStableIdentifier() {
        SubjectId first = SubjectId.create();
        SubjectId second = SubjectId.create();

        assertNotEquals(first, second);
        assertEquals(first.value(), UUID.fromString(first.toString()));
        assertEquals(first, SubjectId.of(first.value()));
    }

    @Test
    void rejectsNullIdentifier() {
        assertThrows(NullPointerException.class, () -> new SubjectId(null));
        assertThrows(NullPointerException.class, () -> SubjectId.of(null));
    }

    @Test
    void distinguishesPersonAndOrganizationReferences() {
        SubjectId id = SubjectId.create();

        assertEquals(SubjectType.PERSON, SubjectReference.person(id).subjectType());
        assertEquals(SubjectType.ORGANIZATION, SubjectReference.organization(id).subjectType());
        assertNotEquals(SubjectReference.person(id), SubjectReference.organization(id));
    }

    @Test
    void rejectsIncompleteReference() {
        SubjectId id = SubjectId.create();

        assertThrows(NullPointerException.class,
                () -> new SubjectReference(null, SubjectType.PERSON));
        assertThrows(NullPointerException.class,
                () -> new SubjectReference(id, null));
    }

    @Test
    void exposesStableSubjectTypeCodes() {
        assertEquals("person", SubjectType.PERSON.code());
        assertEquals("organization", SubjectType.ORGANIZATION.code());
    }
}
