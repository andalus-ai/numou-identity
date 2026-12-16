package tech.kayys.numou.identity.application.profile;

import io.smallrye.mutiny.Uni;
import java.util.Optional;
import tech.kayys.numou.identity.domain.profile.OrganizationProfile;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/** Persistence port for canonical organization profiles; update is revision-checked atomically. */
public interface OrganizationProfileRepository {
    Uni<Optional<VersionedProfile<OrganizationProfile>>> find(SubjectId organizationId);
    Uni<Void> create(OrganizationProfile profile);
    Uni<Void> update(OrganizationProfile profile, long expectedVersion);
}
