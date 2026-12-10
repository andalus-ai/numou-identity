package tech.kayys.numou.identity.domain.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/**
 * Person-owned canonical profile details. Business-specific profiles remain
 * in their owning capabilities; verification proof remains in Security.
 */
public final class PersonProfile extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId personId;
    private final List<ContactPoint> contactPoints;
    private final List<PostalAddress> addresses;
    private final List<ExternalIdentityLink> externalLinks;
    private final List<ProfileAttribute> attributes;

    private PersonProfile(SubjectId personId, List<ContactPoint> contacts,
                          List<PostalAddress> addresses, List<ExternalIdentityLink> links,
                          List<ProfileAttribute> attributes) {
        super(Objects.requireNonNull(personId, "personId must not be null"));
        this.personId = personId;
        this.contactPoints = new ArrayList<>(Objects.requireNonNull(contacts, "contacts must not be null"));
        this.addresses = new ArrayList<>(Objects.requireNonNull(addresses, "addresses must not be null"));
        this.externalLinks = new ArrayList<>(Objects.requireNonNull(links, "links must not be null"));
        this.attributes = new ArrayList<>(Objects.requireNonNull(attributes, "attributes must not be null"));
        validatePrimaryContacts(this.contactPoints);
        validatePrimaryAddresses(this.addresses);
        ensureUniqueContacts(this.contactPoints);
        ensureUniqueLinks(this.externalLinks);
        ensureUniqueAttributes(this.attributes);
    }

    public static PersonProfile empty(SubjectId personId) {
        return new PersonProfile(personId, List.of(), List.of(), List.of(), List.of());
    }

    /** M5 source-compatible reconstitution overload. */
    public static PersonProfile reconstitute(SubjectId personId, List<ContactPoint> contacts,
                                               List<PostalAddress> addresses,
                                               List<ExternalIdentityLink> links) {
        return reconstitute(personId, contacts, addresses, links, List.of());
    }

    public static PersonProfile reconstitute(SubjectId personId, List<ContactPoint> contacts,
                                               List<PostalAddress> addresses,
                                               List<ExternalIdentityLink> links,
                                               List<ProfileAttribute> attributes) {
        return new PersonProfile(personId, contacts, addresses, links, attributes);
    }

    public void addContactPoint(ContactPoint contactPoint) {
        Objects.requireNonNull(contactPoint, "contactPoint must not be null");
        if (contactPoints.stream().anyMatch(existing -> existing.type() == contactPoint.type()
                && existing.value().equals(contactPoint.value()))) {
            throw new IllegalArgumentException("contact point already exists for person");
        }
        if (contactPoint.primary() && contactPoints.stream()
                .anyMatch(existing -> existing.type() == contactPoint.type()
                        && existing.purpose() == contactPoint.purpose() && existing.primary())) {
            throw new IllegalArgumentException("a primary contact point already exists for this type and purpose");
        }
        contactPoints.add(contactPoint);
    }

    public void addAddress(PostalAddress address) {
        Objects.requireNonNull(address, "address must not be null");
        if (addresses.contains(address)) throw new IllegalArgumentException("address already exists for person");
        if (address.primary() && addresses.stream()
                .anyMatch(existing -> existing.purpose() == address.purpose() && existing.primary())) {
            throw new IllegalArgumentException("a primary address already exists for this purpose");
        }
        addresses.add(address);
    }

    public void linkExternalIdentity(ExternalIdentityLink link) {
        Objects.requireNonNull(link, "link must not be null");
        if (externalLinks.stream().anyMatch(existing -> existing.providerKey().equals(link.providerKey())
                && existing.externalSubject().equals(link.externalSubject()))) {
            throw new IllegalArgumentException("external identity link already exists for person");
        }
        externalLinks.add(link);
    }

    /** Replace verification state only after an authoritative Security result. */
    public void recordContactVerification(ContactPointType type, String value,
                                          ContactPointVerificationStatus status) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(status, "status must not be null");
        String normalized = new ContactPoint(type, value, status, false).value();
        for (int i = 0; i < contactPoints.size(); i++) {
            ContactPoint current = contactPoints.get(i);
            if (current.type() == type && current.value().equals(normalized)) {
                contactPoints.set(i, current.withVerificationStatus(status));
                return;
            }
        }
        throw new IllegalArgumentException("contact point does not belong to person");
    }

    /** Insert or replace a namespaced extension attribute. */
    public void putAttribute(ProfileAttribute attribute) {
        Objects.requireNonNull(attribute, "attribute must not be null");
        for (int i = 0; i < attributes.size(); i++) {
            ProfileAttribute current = attributes.get(i);
            if (sameAttributeKey(current, attribute)) {
                attributes.set(i, attribute);
                return;
            }
        }
        attributes.add(attribute);
    }

    public boolean removeAttribute(String namespace, String key) {
        String normalizedNamespace = Objects.requireNonNull(namespace, "namespace must not be null")
                .trim().toLowerCase(java.util.Locale.ROOT);
        String normalizedKey = Objects.requireNonNull(key, "key must not be null")
                .trim().toLowerCase(java.util.Locale.ROOT);
        return attributes.removeIf(attribute -> attribute.namespace().equals(normalizedNamespace)
                && attribute.key().equals(normalizedKey));
    }

    public Optional<ProfileAttribute> attribute(String namespace, String key) {
        String normalizedNamespace = Objects.requireNonNull(namespace, "namespace must not be null")
                .trim().toLowerCase(java.util.Locale.ROOT);
        String normalizedKey = Objects.requireNonNull(key, "key must not be null")
                .trim().toLowerCase(java.util.Locale.ROOT);
        return attributes.stream().filter(attribute -> attribute.namespace().equals(normalizedNamespace)
                && attribute.key().equals(normalizedKey)).findFirst();
    }

    private static boolean sameAttributeKey(ProfileAttribute left, ProfileAttribute right) {
        return left.namespace().equals(right.namespace()) && left.key().equals(right.key());
    }

    private static void validatePrimaryContacts(List<ContactPoint> contacts) {
        for (ContactPointType type : ContactPointType.values()) {
            for (ContactPurpose purpose : ContactPurpose.values()) {
                if (contacts.stream().filter(c -> c.type() == type && c.purpose() == purpose && c.primary()).count() > 1) {
                    throw new IllegalArgumentException("only one primary contact per type and purpose is allowed");
                }
            }
        }
    }

    private static void validatePrimaryAddresses(List<PostalAddress> addresses) {
        for (AddressPurpose purpose : AddressPurpose.values()) {
            if (addresses.stream().filter(a -> a.purpose() == purpose && a.primary()).count() > 1) {
                throw new IllegalArgumentException("only one primary address per purpose is allowed");
            }
        }
    }

    private static void ensureUniqueContacts(List<ContactPoint> contacts) {
        for (int i = 0; i < contacts.size(); i++) {
            ContactPoint current = contacts.get(i);
            if (contacts.subList(0, i).stream().anyMatch(c ->
                    c.type() == current.type() && c.value().equals(current.value()))) {
                throw new IllegalArgumentException("duplicate contact point");
            }
        }
    }

    private static void ensureUniqueLinks(List<ExternalIdentityLink> links) {
        for (int i = 0; i < links.size(); i++) {
            ExternalIdentityLink current = links.get(i);
            if (links.subList(0, i).stream().anyMatch(existing ->
                    existing.providerKey().equals(current.providerKey())
                            && existing.externalSubject().equals(current.externalSubject()))) {
                throw new IllegalArgumentException("duplicate external identity link");
            }
        }
    }

    private static void ensureUniqueAttributes(List<ProfileAttribute> attributes) {
        for (int i = 0; i < attributes.size(); i++) {
            ProfileAttribute current = attributes.get(i);
            if (attributes.subList(0, i).stream().anyMatch(existing -> sameAttributeKey(existing, current))) {
                throw new IllegalArgumentException("duplicate profile attribute namespace/key");
            }
        }
    }

    @Override public SubjectId id() { return personId; }
    public List<ContactPoint> contactPoints() { return List.copyOf(contactPoints); }
    public List<PostalAddress> addresses() { return List.copyOf(addresses); }
    public List<ExternalIdentityLink> externalLinks() { return List.copyOf(externalLinks); }
    public List<ProfileAttribute> attributes() { return List.copyOf(attributes); }
}
