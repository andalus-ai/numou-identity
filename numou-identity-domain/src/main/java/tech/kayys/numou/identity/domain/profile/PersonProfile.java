package tech.kayys.numou.identity.domain.profile;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/** Person-owned canonical profile details; business profiles remain capability-owned. */
public final class PersonProfile extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId personId;
    private final ProfileDetails details;

    private PersonProfile(SubjectId personId, ProfileDetails details) {
        super(Objects.requireNonNull(personId, "personId must not be null"));
        this.personId = personId;
        this.details = Objects.requireNonNull(details, "details must not be null");
    }

    public static PersonProfile empty(SubjectId personId) {
        return new PersonProfile(personId, ProfileDetails.empty());
    }

    /** M5 source-compatible reconstitution overload. */
    public static PersonProfile reconstitute(SubjectId personId, List<ContactPoint> contacts,
            List<PostalAddress> addresses, List<ExternalIdentityLink> links) {
        return reconstitute(personId, contacts, addresses, links, List.of());
    }

    public static PersonProfile reconstitute(SubjectId personId, List<ContactPoint> contacts,
            List<PostalAddress> addresses, List<ExternalIdentityLink> links,
            List<ProfileAttribute> attributes) {
        return new PersonProfile(personId, ProfileDetails.reconstitute(contacts, addresses, links, attributes));
    }

    public void addContactPoint(ContactPoint contactPoint) { details.addContact(contactPoint); }
    public void addAddress(PostalAddress address) { details.addAddress(address); }
    public void linkExternalIdentity(ExternalIdentityLink link) { details.linkExternalIdentity(link); }

    /** Record verification only after an authoritative Security result. */
    public void recordContactVerification(ContactPointType type, String value,
            ContactPointVerificationStatus status) {
        details.recordContactVerification(type, value, status);
    }

    public void putAttribute(ProfileAttribute attribute) { details.putAttribute(attribute); }
    public boolean removeAttribute(String namespace, String key) { return details.removeAttribute(namespace, key); }
    public Optional<ProfileAttribute> attribute(String namespace, String key) {
        return details.attribute(namespace, key);
    }

    @Override public SubjectId id() { return personId; }
    public List<ContactPoint> contactPoints() { return details.contacts(); }
    public List<PostalAddress> addresses() { return details.addresses(); }
    public List<ExternalIdentityLink> externalLinks() { return details.externalLinks(); }
    public List<ProfileAttribute> attributes() { return details.attributes(); }
}
