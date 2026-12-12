package tech.kayys.numou.identity.domain.profile;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/** Organization-owned profile details; legal identity remains in Organization. */
public final class OrganizationProfile extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId organizationId;
    private final ProfileDetails details;

    private OrganizationProfile(SubjectId organizationId, ProfileDetails details) {
        super(Objects.requireNonNull(organizationId, "organizationId must not be null"));
        this.organizationId = organizationId;
        this.details = Objects.requireNonNull(details, "details must not be null");
    }

    public static OrganizationProfile empty(SubjectId organizationId) {
        return new OrganizationProfile(organizationId, ProfileDetails.empty());
    }

    public static OrganizationProfile reconstitute(SubjectId organizationId,
            List<ContactPoint> contacts, List<PostalAddress> addresses,
            List<ExternalIdentityLink> links, List<ProfileAttribute> attributes) {
        return new OrganizationProfile(organizationId,
                ProfileDetails.reconstitute(contacts, addresses, links, attributes));
    }

    public void addContactPoint(ContactPoint contact) { details.addContact(contact); }
    public void addAddress(PostalAddress address) { details.addAddress(address); }
    public void linkExternalIdentity(ExternalIdentityLink link) { details.linkExternalIdentity(link); }

    /** Record verification only after an authoritative Security result. */
    public void recordContactVerification(ContactPointType type, String value,
            ContactPointVerificationStatus status) {
        details.recordContactVerification(type, value, status);
    }

    public void putAttribute(ProfileAttribute attribute) { details.putAttribute(attribute); }
    public Optional<ProfileAttribute> attribute(String namespace, String key) {
        return details.attribute(namespace, key);
    }
    public boolean removeAttribute(String namespace, String key) {
        return details.removeAttribute(namespace, key);
    }

    @Override public SubjectId id() { return organizationId; }
    public List<ContactPoint> contactPoints() { return details.contacts(); }
    public List<PostalAddress> addresses() { return details.addresses(); }
    public List<ExternalIdentityLink> externalLinks() { return details.externalLinks(); }
    public List<ProfileAttribute> attributes() { return details.attributes(); }
}
