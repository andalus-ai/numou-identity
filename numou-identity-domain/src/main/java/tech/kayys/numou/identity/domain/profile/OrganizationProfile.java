package tech.kayys.numou.identity.domain.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/**
 * Organization-owned canonical profile details. Legal identity remains in
 * {@code Organization}; business relationships and tenant membership remain
 * in their owning capabilities.
 */
public final class OrganizationProfile extends AbstractAggregateRoot<SubjectId> {
    private final SubjectId organizationId;
    private final List<ContactPoint> contactPoints;
    private final List<PostalAddress> addresses;
    private final List<ExternalIdentityLink> externalLinks;
    private final List<ProfileAttribute> attributes;

    private OrganizationProfile(SubjectId organizationId, List<ContactPoint> contacts,
            List<PostalAddress> addresses, List<ExternalIdentityLink> links,
            List<ProfileAttribute> attributes) {
        super(Objects.requireNonNull(organizationId, "organizationId must not be null"));
        this.organizationId = organizationId;
        this.contactPoints = new ArrayList<>(Objects.requireNonNull(contacts, "contacts must not be null"));
        this.addresses = new ArrayList<>(Objects.requireNonNull(addresses, "addresses must not be null"));
        this.externalLinks = new ArrayList<>(Objects.requireNonNull(links, "links must not be null"));
        this.attributes = new ArrayList<>(Objects.requireNonNull(attributes, "attributes must not be null"));
        validate(this.contactPoints, this.addresses, this.externalLinks, this.attributes);
    }

    public static OrganizationProfile empty(SubjectId organizationId) {
        return new OrganizationProfile(organizationId, List.of(), List.of(), List.of(), List.of());
    }

    public static OrganizationProfile reconstitute(SubjectId organizationId,
            List<ContactPoint> contacts, List<PostalAddress> addresses,
            List<ExternalIdentityLink> links, List<ProfileAttribute> attributes) {
        return new OrganizationProfile(organizationId, contacts, addresses, links, attributes);
    }

    public void addContactPoint(ContactPoint contact) {
        Objects.requireNonNull(contact, "contact must not be null");
        if (contactPoints.stream().anyMatch(c -> c.type() == contact.type() && c.value().equals(contact.value())))
            throw new IllegalArgumentException("contact point already exists for organization");
        if (contact.primary() && contactPoints.stream().anyMatch(c -> c.type() == contact.type()
                && c.purpose() == contact.purpose() && c.primary()))
            throw new IllegalArgumentException("a primary contact point already exists for this type and purpose");
        contactPoints.add(contact);
    }

    public void addAddress(PostalAddress address) {
        Objects.requireNonNull(address, "address must not be null");
        if (addresses.contains(address)) throw new IllegalArgumentException("address already exists for organization");
        if (address.primary() && addresses.stream().anyMatch(a -> a.purpose() == address.purpose() && a.primary()))
            throw new IllegalArgumentException("a primary address already exists for this purpose");
        addresses.add(address);
    }

    public void linkExternalIdentity(ExternalIdentityLink link) {
        Objects.requireNonNull(link, "link must not be null");
        if (externalLinks.stream().anyMatch(l -> l.providerKey().equals(link.providerKey())
                && l.externalSubject().equals(link.externalSubject())))
            throw new IllegalArgumentException("external identity link already exists for organization");
        externalLinks.add(link);
    }

    /** Call only after Security reports a successful verification result. */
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
        throw new IllegalArgumentException("contact point does not belong to organization");
    }

    public void putAttribute(ProfileAttribute attribute) {
        Objects.requireNonNull(attribute, "attribute must not be null");
        for (int i = 0; i < attributes.size(); i++) {
            ProfileAttribute current = attributes.get(i);
            if (current.namespace().equals(attribute.namespace()) && current.key().equals(attribute.key())) {
                attributes.set(i, attribute);
                return;
            }
        }
        attributes.add(attribute);
    }

    public Optional<ProfileAttribute> attribute(String namespace, String key) {
        String ns = Objects.requireNonNull(namespace, "namespace must not be null").trim().toLowerCase(java.util.Locale.ROOT);
        String normalizedKey = Objects.requireNonNull(key, "key must not be null").trim().toLowerCase(java.util.Locale.ROOT);
        return attributes.stream().filter(a -> a.namespace().equals(ns) && a.key().equals(normalizedKey)).findFirst();
    }

    public boolean removeAttribute(String namespace, String key) {
        String ns = Objects.requireNonNull(namespace, "namespace must not be null").trim().toLowerCase(java.util.Locale.ROOT);
        String normalizedKey = Objects.requireNonNull(key, "key must not be null").trim().toLowerCase(java.util.Locale.ROOT);
        return attributes.removeIf(a -> a.namespace().equals(ns) && a.key().equals(normalizedKey));
    }

    private static void validate(List<ContactPoint> contacts, List<PostalAddress> addresses,
            List<ExternalIdentityLink> links, List<ProfileAttribute> attributes) {
        for (int i = 0; i < contacts.size(); i++) {
            ContactPoint c = contacts.get(i);
            for (int j = 0; j < i; j++) {
                ContactPoint previous = contacts.get(j);
                if (previous.type() == c.type() && previous.value().equals(c.value()))
                    throw new IllegalArgumentException("duplicate contact point");
                if (c.primary() && previous.primary() && previous.type() == c.type()
                        && previous.purpose() == c.purpose())
                    throw new IllegalArgumentException("duplicate primary contact point");
            }
        }
        for (int i = 0; i < addresses.size(); i++) {
            PostalAddress a = addresses.get(i);
            for (int j = 0; j < i; j++) {
                PostalAddress previous = addresses.get(j);
                if (a.equals(previous)) throw new IllegalArgumentException("duplicate address");
                if (a.primary() && previous.primary() && a.purpose() == previous.purpose())
                    throw new IllegalArgumentException("duplicate primary address");
            }
        }
        for (int i = 0; i < links.size(); i++) {
            ExternalIdentityLink link = links.get(i);
            for (int j = 0; j < i; j++) {
                ExternalIdentityLink previous = links.get(j);
                if (link.providerKey().equals(previous.providerKey())
                        && link.externalSubject().equals(previous.externalSubject()))
                    throw new IllegalArgumentException("duplicate external identity link");
            }
        }
        for (int i = 0; i < attributes.size(); i++) {
            ProfileAttribute attribute = attributes.get(i);
            for (int j = 0; j < i; j++) {
                ProfileAttribute previous = attributes.get(j);
                if (attribute.namespace().equals(previous.namespace()) && attribute.key().equals(previous.key()))
                    throw new IllegalArgumentException("duplicate profile attribute namespace/key");
            }
        }
    }

    @Override public SubjectId id() { return organizationId; }
    public List<ContactPoint> contactPoints() { return List.copyOf(contactPoints); }
    public List<PostalAddress> addresses() { return List.copyOf(addresses); }
    public List<ExternalIdentityLink> externalLinks() { return List.copyOf(externalLinks); }
    public List<ProfileAttribute> attributes() { return List.copyOf(attributes); }
}
