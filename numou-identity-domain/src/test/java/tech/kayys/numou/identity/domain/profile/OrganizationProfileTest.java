package tech.kayys.numou.identity.domain.profile;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.identity.domain.subject.SubjectId;

class OrganizationProfileTest {
    @Test
    void supportsMultipleContactsAndPrimaryPerTypeAndPurpose() {
        OrganizationProfile profile = OrganizationProfile.empty(SubjectId.create());
        profile.addContactPoint(new ContactPoint(ContactPointType.EMAIL, "info@example.org",
                ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.WORK, "General"));
        profile.addContactPoint(new ContactPoint(ContactPointType.EMAIL, "billing@example.org",
                ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.BILLING, "Billing"));
        profile.addContactPoint(ContactPoint.phone("+628123456789"));
        assertEquals(3, profile.contactPoints().size());
        assertThrows(IllegalArgumentException.class, () -> profile.addContactPoint(
                new ContactPoint(ContactPointType.EMAIL, "other@example.org",
                        ContactPointVerificationStatus.UNVERIFIED, true, ContactPurpose.WORK, "Other")));
    }

    @Test
    void supportsMultipleAddressesAndPurposeScopedPrimary() {
        OrganizationProfile profile = OrganizationProfile.empty(SubjectId.create());
        profile.addAddress(new PostalAddress(List.of("Jl. Asia Afrika 1"), "Bandung",
                "Jawa Barat", null, "ID", AddressPurpose.REGISTERED, "Registered office", true));
        profile.addAddress(new PostalAddress(List.of("Jl. Merdeka 2"), "Bandung",
                "Jawa Barat", "40111", "ID", AddressPurpose.SHIPPING, "Warehouse", true));
        assertEquals(2, profile.addresses().size());
        assertThrows(IllegalArgumentException.class, () -> profile.addAddress(
                new PostalAddress(List.of("Jl. Dago 3"), "Bandung", "Jawa Barat",
                        null, "ID", AddressPurpose.REGISTERED, "Second registered office", true)));
    }

    @Test
    void supportsExternalReferencesAndCapabilityOwnedAttributes() {
        OrganizationProfile profile = OrganizationProfile.empty(SubjectId.create());
        profile.linkExternalIdentity(new ExternalIdentityLink("national-registry", "org-123"));
        profile.putAttribute(ProfileAttribute.text("commerce", "merchant-category", "retail", 1));
        profile.putAttribute(ProfileAttribute.text("commerce", "merchant-category", "wholesale", 1));
        assertEquals("wholesale", profile.attribute("COMMERCE", "merchant-category").orElseThrow().value());
        assertEquals(1, profile.attributes().size());
        assertTrue(profile.removeAttribute("commerce", "merchant-category"));
        assertThrows(IllegalArgumentException.class, () -> profile.linkExternalIdentity(
                new ExternalIdentityLink("national-registry", "org-123")));
    }

    @Test
    void reconstitutionRejectsDuplicateAttributesAndReturnsImmutableCollections() {
        ProfileAttribute a = ProfileAttribute.text("crm", "segment", "one", 1);
        ProfileAttribute b = ProfileAttribute.text("crm", "segment", "two", 1);
        assertThrows(IllegalArgumentException.class, () -> OrganizationProfile.reconstitute(
                SubjectId.create(), List.of(), List.of(), List.of(), List.of(a, b)));
        OrganizationProfile profile = OrganizationProfile.empty(SubjectId.create());
        assertThrows(UnsupportedOperationException.class, () -> profile.attributes().add(a));
    }

    @Test
    void verificationRequiresAnOwnedContactPoint() {
        OrganizationProfile profile = OrganizationProfile.empty(SubjectId.create());
        profile.addContactPoint(ContactPoint.email("info@example.org"));
        profile.recordContactVerification(ContactPointType.EMAIL, "INFO@example.org",
                ContactPointVerificationStatus.VERIFIED);
        assertEquals(ContactPointVerificationStatus.VERIFIED,
                profile.contactPoints().get(0).verificationStatus());
        assertThrows(IllegalArgumentException.class, () -> profile.recordContactVerification(
                ContactPointType.EMAIL, "missing@example.org", ContactPointVerificationStatus.VERIFIED));
    }
}
