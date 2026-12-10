package tech.kayys.numou.identity.domain.profile;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.identity.domain.subject.SubjectId;

class PersonProfileTest {

    @Test
    void normalizesEmailAndRequiresE164Phone() {
        assertEquals("person@example.com", ContactPoint.email(" Person@Example.com ").value());
        assertThrows(IllegalArgumentException.class, () -> ContactPoint.phone("08123456789"));
        assertEquals("+628123456789", ContactPoint.phone("+628123456789").value());
    }

    @Test
    void addsUniqueContactsAndOnlyOnePrimaryPerType() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        profile.addContactPoint(new ContactPoint(ContactPointType.EMAIL, "a@example.com",
                ContactPointVerificationStatus.UNVERIFIED, true));
        assertThrows(IllegalArgumentException.class, () -> profile.addContactPoint(
                new ContactPoint(ContactPointType.EMAIL, "A@example.com",
                        ContactPointVerificationStatus.UNVERIFIED, false)));
        assertThrows(IllegalArgumentException.class, () -> profile.addContactPoint(
                new ContactPoint(ContactPointType.EMAIL, "b@example.com",
                        ContactPointVerificationStatus.UNVERIFIED, true)));
        assertEquals(1, profile.contactPoints().size());
    }

    @Test
    void acceptsCountryAwareAddressWithoutAssumingPostalCode() {
        PostalAddress address = new PostalAddress(List.of("Jl. Merdeka 1"), "Bandung",
                "Jawa Barat", null, "id");
        assertEquals("ID", address.countryCode());
        assertNull(address.postalCode());
    }

    @Test
    void rejectsDuplicateExternalLinksAndDoesNotExposeMutableCollections() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        ExternalIdentityLink link = new ExternalIdentityLink("Example-IDP", "subject-123");
        profile.linkExternalIdentity(link);
        assertThrows(IllegalArgumentException.class, () -> profile.linkExternalIdentity(link));
        assertThrows(UnsupportedOperationException.class,
                () -> profile.externalLinks().add(new ExternalIdentityLink("another-idp", "subject-456")));
    }

    @Test
    void onlyRecordsVerificationForAnOwnedContactPoint() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        profile.addContactPoint(ContactPoint.email("person@example.com"));
        profile.recordContactVerification(ContactPointType.EMAIL, "PERSON@example.com",
                ContactPointVerificationStatus.VERIFIED, java.time.Instant.parse("2026-12-10T00:00:00Z"));
        assertEquals(ContactPointVerificationStatus.VERIFIED, profile.contactPoints().getFirst().verificationStatus());
        assertThrows(IllegalArgumentException.class, () -> profile.recordContactVerification(
                ContactPointType.EMAIL, "other@example.com", ContactPointVerificationStatus.VERIFIED,
                java.time.Instant.parse("2026-12-10T00:00:00Z")));
    }
}
