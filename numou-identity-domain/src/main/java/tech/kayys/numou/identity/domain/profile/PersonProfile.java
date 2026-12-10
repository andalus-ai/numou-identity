package tech.kayys.numou.identity.domain.profile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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

    private PersonProfile(SubjectId personId, List<ContactPoint> contacts,
                          List<PostalAddress> addresses, List<ExternalIdentityLink> links) {
        super(Objects.requireNonNull(personId, "personId must not be null"));
        this.personId = personId;
        this.contactPoints = new ArrayList<>(Objects.requireNonNull(contacts, "contacts must not be null"));
        this.addresses = new ArrayList<>(Objects.requireNonNull(addresses, "addresses must not be null"));
        this.externalLinks = new ArrayList<>(Objects.requireNonNull(links, "links must not be null"));
        validatePrimaryContacts(this.contactPoints);
        ensureUniqueContacts(this.contactPoints);
        ensureUniqueLinks(this.externalLinks);
    }

    public static PersonProfile empty(SubjectId personId) {
        return new PersonProfile(personId, List.of(), List.of(), List.of());
    }

    public static PersonProfile reconstitute(SubjectId personId, List<ContactPoint> contacts,
                                               List<PostalAddress> addresses,
                                               List<ExternalIdentityLink> links) {
        return new PersonProfile(personId, contacts, addresses, links);
    }

    public void addContactPoint(ContactPoint contactPoint) {
        Objects.requireNonNull(contactPoint, "contactPoint must not be null");
        if (contactPoints.contains(contactPoint)
                || contactPoints.stream().anyMatch(existing -> existing.type() == contactPoint.type()
                && existing.value().equals(contactPoint.value()))) {
            throw new IllegalArgumentException("contact point already exists for person");
        }
        if (contactPoint.primary() && contactPoints.stream()
                .anyMatch(existing -> existing.type() == contactPoint.type() && existing.primary())) {
            throw new IllegalArgumentException("a primary contact point already exists for this type");
        }
        contactPoints.add(contactPoint);
    }

    public void addAddress(PostalAddress address) {
        Objects.requireNonNull(address, "address must not be null");
        if (addresses.contains(address)) throw new IllegalArgumentException("address already exists for person");
        addresses.add(address);
    }

    public void linkExternalIdentity(ExternalIdentityLink link) {
        Objects.requireNonNull(link, "link must not be null");
        if (externalLinks.contains(link)
                || externalLinks.stream().anyMatch(existing -> existing.providerKey().equals(link.providerKey())
                && existing.externalSubject().equals(link.externalSubject()))) {
            throw new IllegalArgumentException("external identity link already exists for person");
        }
        externalLinks.add(link);
    }

    /** Replace verification state only after an authoritative Security result. */
    public void recordContactVerification(ContactPointType type, String value,
                                          ContactPointVerificationStatus status, Instant occurredAt) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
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

    private static void validatePrimaryContacts(List<ContactPoint> contacts) {
        for (ContactPointType type : ContactPointType.values()) {
            if (contacts.stream().filter(c -> c.type() == type && c.primary()).count() > 1) {
                throw new IllegalArgumentException("only one primary contact point per type is allowed");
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
            if (links.subList(0, i).contains(current)) throw new IllegalArgumentException("duplicate external link");
        }
    }

    @Override public SubjectId id() { return personId; }
    public List<ContactPoint> contactPoints() { return List.copyOf(contactPoints); }
    public List<PostalAddress> addresses() { return List.copyOf(addresses); }
    public List<ExternalIdentityLink> externalLinks() { return List.copyOf(externalLinks); }
}
