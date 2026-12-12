package tech.kayys.numou.identity.domain.profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Shared mutable profile-details component owned by a single PersonProfile
 * or OrganizationProfile aggregate. It centralizes profile invariants without
 * introducing a cross-subject repository or persistence concern.
 */
final class ProfileDetails {
    private final List<ContactPoint> contacts;
    private final List<PostalAddress> addresses;
    private final List<ExternalIdentityLink> externalLinks;
    private final List<ProfileAttribute> attributes;

    private ProfileDetails(List<ContactPoint> contacts, List<PostalAddress> addresses,
            List<ExternalIdentityLink> externalLinks, List<ProfileAttribute> attributes) {
        this.contacts = new ArrayList<>(Objects.requireNonNull(contacts, "contacts must not be null"));
        this.addresses = new ArrayList<>(Objects.requireNonNull(addresses, "addresses must not be null"));
        this.externalLinks = new ArrayList<>(Objects.requireNonNull(externalLinks, "externalLinks must not be null"));
        this.attributes = new ArrayList<>(Objects.requireNonNull(attributes, "attributes must not be null"));
        validateAll();
    }

    static ProfileDetails empty() {
        return reconstitute(List.of(), List.of(), List.of(), List.of());
    }

    static ProfileDetails reconstitute(List<ContactPoint> contacts, List<PostalAddress> addresses,
            List<ExternalIdentityLink> links, List<ProfileAttribute> attributes) {
        return new ProfileDetails(contacts, addresses, links, attributes);
    }

    void addContact(ContactPoint contact) {
        Objects.requireNonNull(contact, "contact must not be null");
        if (contacts.stream().anyMatch(existing -> sameContact(existing, contact)))
            throw new IllegalArgumentException("contact point already exists");
        if (contact.primary() && contacts.stream().anyMatch(existing -> existing.primary()
                && existing.type() == contact.type() && existing.purpose() == contact.purpose()))
            throw new IllegalArgumentException("a primary contact point already exists for this type and purpose");
        contacts.add(contact);
    }

    void addAddress(PostalAddress address) {
        Objects.requireNonNull(address, "address must not be null");
        if (addresses.contains(address)) throw new IllegalArgumentException("address already exists");
        if (address.primary() && addresses.stream().anyMatch(existing -> existing.primary()
                && existing.purpose() == address.purpose()))
            throw new IllegalArgumentException("a primary address already exists for this purpose");
        addresses.add(address);
    }

    void linkExternalIdentity(ExternalIdentityLink link) {
        Objects.requireNonNull(link, "link must not be null");
        if (externalLinks.stream().anyMatch(existing -> sameExternalLink(existing, link)))
            throw new IllegalArgumentException("external identity link already exists");
        externalLinks.add(link);
    }

    void recordContactVerification(ContactPointType type, String value, ContactPointVerificationStatus status) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(status, "status must not be null");
        String normalized = new ContactPoint(type, value, status, false).value();
        for (int i = 0; i < contacts.size(); i++) {
            ContactPoint current = contacts.get(i);
            if (current.type() == type && current.value().equals(normalized)) {
                contacts.set(i, current.withVerificationStatus(status));
                return;
            }
        }
        throw new IllegalArgumentException("contact point does not belong to this subject");
    }

    void putAttribute(ProfileAttribute attribute) {
        Objects.requireNonNull(attribute, "attribute must not be null");
        for (int i = 0; i < attributes.size(); i++) {
            if (sameAttributeKey(attributes.get(i), attribute)) {
                attributes.set(i, attribute);
                return;
            }
        }
        attributes.add(attribute);
    }

    Optional<ProfileAttribute> attribute(String namespace, String key) {
        String ns = normalizeKeyPart(namespace, "namespace");
        String normalizedKey = normalizeKeyPart(key, "key");
        return attributes.stream().filter(a -> a.namespace().equals(ns) && a.key().equals(normalizedKey)).findFirst();
    }

    boolean removeAttribute(String namespace, String key) {
        String ns = normalizeKeyPart(namespace, "namespace");
        String normalizedKey = normalizeKeyPart(key, "key");
        return attributes.removeIf(a -> a.namespace().equals(ns) && a.key().equals(normalizedKey));
    }

    List<ContactPoint> contacts() { return List.copyOf(contacts); }
    List<PostalAddress> addresses() { return List.copyOf(addresses); }
    List<ExternalIdentityLink> externalLinks() { return List.copyOf(externalLinks); }
    List<ProfileAttribute> attributes() { return List.copyOf(attributes); }

    private void validateAll() {
        for (int i = 0; i < contacts.size(); i++) {
            ContactPoint current = contacts.get(i);
            for (int j = 0; j < i; j++) {
                ContactPoint previous = contacts.get(j);
                if (sameContact(previous, current)) throw new IllegalArgumentException("duplicate contact point");
                if (current.primary() && previous.primary() && previous.type() == current.type()
                        && previous.purpose() == current.purpose())
                    throw new IllegalArgumentException("duplicate primary contact point");
            }
        }
        for (int i = 0; i < addresses.size(); i++) {
            PostalAddress current = addresses.get(i);
            for (int j = 0; j < i; j++) {
                PostalAddress previous = addresses.get(j);
                if (current.equals(previous)) throw new IllegalArgumentException("duplicate address");
                if (current.primary() && previous.primary() && previous.purpose() == current.purpose())
                    throw new IllegalArgumentException("duplicate primary address");
            }
        }
        for (int i = 0; i < externalLinks.size(); i++) {
            ExternalIdentityLink current = externalLinks.get(i);
            for (int j = 0; j < i; j++) {
                if (sameExternalLink(externalLinks.get(j), current))
                    throw new IllegalArgumentException("duplicate external identity link");
            }
        }
        for (int i = 0; i < attributes.size(); i++) {
            ProfileAttribute current = attributes.get(i);
            for (int j = 0; j < i; j++) {
                if (sameAttributeKey(attributes.get(j), current))
                    throw new IllegalArgumentException("duplicate profile attribute namespace/key");
            }
        }
    }

    private static boolean sameContact(ContactPoint left, ContactPoint right) {
        return left.type() == right.type() && left.value().equals(right.value());
    }

    private static boolean sameExternalLink(ExternalIdentityLink left, ExternalIdentityLink right) {
        return left.providerKey().equals(right.providerKey())
                && left.externalSubject().equals(right.externalSubject());
    }

    private static boolean sameAttributeKey(ProfileAttribute left, ProfileAttribute right) {
        return left.namespace().equals(right.namespace()) && left.key().equals(right.key());
    }

    private static String normalizeKeyPart(String value, String name) {
        return Objects.requireNonNull(value, name + " must not be null").trim().toLowerCase(Locale.ROOT);
    }
}
