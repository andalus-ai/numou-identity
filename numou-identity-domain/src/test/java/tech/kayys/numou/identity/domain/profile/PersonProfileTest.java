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
    void supportsMultipleContactsWithPurposeAndPrimaryPerPurpose() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        profile.addContactPoint(new ContactPoint(ContactPointType.EMAIL, "personal@example.com",
                ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.PERSONAL, "Personal email"));
        profile.addContactPoint(new ContactPoint(ContactPointType.EMAIL, "work@example.com",
                ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.WORK, "Work email"));
        profile.addContactPoint(new ContactPoint(ContactPointType.PHONE, "+628123456789",
                ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.PERSONAL, "Mobile"));
        assertEquals(3, profile.contactPoints().size());

        assertThrows(IllegalArgumentException.class, () -> profile.addContactPoint(
                new ContactPoint(ContactPointType.EMAIL, "another@example.com",
                        ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.WORK, "Second work email")));
        assertThrows(IllegalArgumentException.class, () -> profile.addContactPoint(
                new ContactPoint(ContactPointType.EMAIL, "WORK@example.com",
                        ContactPointVerificationStatus.UNVERIFIED, false, ContactPurpose.OTHER, null)));
    }

    @Test
    void supportsMultipleAddressesAndOnePrimaryPerPurpose() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        profile.addAddress(new PostalAddress(List.of("Jl. Merdeka 1"), "Bandung",
                "Jawa Barat", null, "id", AddressPurpose.HOME, "Home", true));
        profile.addAddress(new PostalAddress(List.of("Jl. Asia Afrika 2"), "Bandung",
                "Jawa Barat", "40111", "ID", AddressPurpose.WORK, "Office", true));
        profile.addAddress(new PostalAddress(List.of("Jl. Merdeka 1"), "Bandung",
                "Jawa Barat", null, "ID", AddressPurpose.SHIPPING, "Delivery", true));
        assertEquals(3, profile.addresses().size());

        assertThrows(IllegalArgumentException.class, () -> profile.addAddress(
                new PostalAddress(List.of("Jl. Dago 3"), "Bandung", "Jawa Barat",
                        null, "ID", AddressPurpose.HOME, "Second home", true)));
    }

    @Test
    void acceptsCountryAwareAddressWithoutAssumingPostalCode() {
        PostalAddress address = new PostalAddress(List.of("Jl. Merdeka 1"), "Bandung",
                "Jawa Barat", null, "id");
        assertEquals("ID", address.countryCode());
        assertNull(address.postalCode());
        assertEquals(AddressPurpose.OTHER, address.purpose());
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
                ContactPointVerificationStatus.VERIFIED);
        assertEquals(ContactPointVerificationStatus.VERIFIED, profile.contactPoints().get(0).verificationStatus());
        assertThrows(IllegalArgumentException.class, () -> profile.recordContactVerification(
                ContactPointType.EMAIL, "other@example.com", ContactPointVerificationStatus.VERIFIED));
    }

    @Test
    void storesTypedNamespacedCustomAttributesAndReplacesByKey() {
        PersonProfile profile = PersonProfile.empty(SubjectId.create());
        profile.putAttribute(ProfileAttribute.text("workforce", "preferred-name", "Ayu", 1));
        profile.putAttribute(ProfileAttribute.decimal("crm", "loyalty-score", "12.500", 2));
        profile.putAttribute(ProfileAttribute.bool("workforce", "is-contractor", true, 1));

        assertEquals("12.5", profile.attribute("CRM", "loyalty-score").orElseThrow().value());
        assertEquals(3, profile.attributes().size());

        profile.putAttribute(ProfileAttribute.decimal("crm", "loyalty-score", "13", 2));
        assertEquals("13", profile.attribute("crm", "loyalty-score").orElseThrow().value());
        assertEquals(3, profile.attributes().size());
        assertTrue(profile.removeAttribute("workforce", "is-contractor"));
        assertFalse(profile.removeAttribute("workforce", "is-contractor"));
    }

    @Test
    void validatesAttributeTypesNamespacesAndVersions() {
        assertThrows(IllegalArgumentException.class,
                () -> ProfileAttribute.bool("crm", "active", "yes", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ProfileAttribute.date("crm", "joined-at", "not-a-date", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ProfileAttribute.text("Invalid Namespace", "field", "x", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ProfileAttribute.text("crm", "field", "x", 0));
    }

    @Test
    void rejectsDuplicateAttributeKeysDuringReconstitution() {
        SubjectId id = SubjectId.create();
        ProfileAttribute first = ProfileAttribute.text("workforce", "grade", "A", 1);
        ProfileAttribute second = ProfileAttribute.text("workforce", "grade", "B", 1);
        assertThrows(IllegalArgumentException.class, () -> PersonProfile.reconstitute(
                id, List.of(), List.of(), List.of(), List.of(first, second)));
    }
}
