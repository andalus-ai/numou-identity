package tech.kayys.numou.identity.application.profile;

import io.smallrye.mutiny.Uni;
import java.util.Objects;
import java.util.Optional;
import tech.kayys.numou.identity.application.security.AuthorizationRequirement;
import tech.kayys.numou.identity.application.service.AuthorizationService;
import tech.kayys.numou.identity.domain.profile.OrganizationProfile;
import tech.kayys.numou.identity.domain.profile.PersonProfile;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/**
 * Application boundary for canonical profile access.
 * Tenant membership and permission checks are delegated to the existing
 * Security/Core-facing AuthorizationService before every repository operation.
 */
public final class ProfileApplicationService {
    private static final AuthorizationRequirement PERSON_READ =
            AuthorizationRequirement.permission("identity.person-profile", "read");
    private static final AuthorizationRequirement PERSON_CREATE =
            AuthorizationRequirement.permission("identity.person-profile", "create");
    private static final AuthorizationRequirement PERSON_UPDATE =
            AuthorizationRequirement.permission("identity.person-profile", "update");
    private static final AuthorizationRequirement ORGANIZATION_READ =
            AuthorizationRequirement.permission("identity.organization-profile", "read");
    private static final AuthorizationRequirement ORGANIZATION_CREATE =
            AuthorizationRequirement.permission("identity.organization-profile", "create");
    private static final AuthorizationRequirement ORGANIZATION_UPDATE =
            AuthorizationRequirement.permission("identity.organization-profile", "update");

    private final AuthorizationService authorization;
    private final PersonProfileRepository people;
    private final OrganizationProfileRepository organizations;

    public ProfileApplicationService(AuthorizationService authorization,
            PersonProfileRepository people, OrganizationProfileRepository organizations) {
        this.authorization = Objects.requireNonNull(authorization, "authorization must not be null");
        this.people = Objects.requireNonNull(people, "people repository must not be null");
        this.organizations = Objects.requireNonNull(organizations, "organizations repository must not be null");
    }

    public Uni<Optional<VersionedProfile<PersonProfile>>> findPerson(String tenantId, SubjectId personId) {
        Objects.requireNonNull(personId, "personId must not be null");
        return authorization.require(tenantId, PERSON_READ).chain(() -> people.find(personId));
    }

    public Uni<Void> createPerson(String tenantId, PersonProfile profile) {
        Objects.requireNonNull(profile, "profile must not be null");
        return authorization.require(tenantId, PERSON_CREATE).chain(() -> people.create(profile));
    }

    public Uni<Void> updatePerson(String tenantId, PersonProfile profile, long expectedVersion) {
        Objects.requireNonNull(profile, "profile must not be null");
        requireVersion(expectedVersion);
        return authorization.require(tenantId, PERSON_UPDATE)
                .chain(() -> people.update(profile, expectedVersion));
    }

    public Uni<Optional<VersionedProfile<OrganizationProfile>>> findOrganization(
            String tenantId, SubjectId organizationId) {
        Objects.requireNonNull(organizationId, "organizationId must not be null");
        return authorization.require(tenantId, ORGANIZATION_READ)
                .chain(() -> organizations.find(organizationId));
    }

    public Uni<Void> createOrganization(String tenantId, OrganizationProfile profile) {
        Objects.requireNonNull(profile, "profile must not be null");
        return authorization.require(tenantId, ORGANIZATION_CREATE)
                .chain(() -> organizations.create(profile));
    }

    public Uni<Void> updateOrganization(String tenantId, OrganizationProfile profile, long expectedVersion) {
        Objects.requireNonNull(profile, "profile must not be null");
        requireVersion(expectedVersion);
        return authorization.require(tenantId, ORGANIZATION_UPDATE)
                .chain(() -> organizations.update(profile, expectedVersion));
    }

    private static void requireVersion(long version) {
        if (version < 0) throw new IllegalArgumentException("expectedVersion must not be negative");
    }
}
