package tech.kayys.numou.identity.application.profile;

import io.smallrye.mutiny.Uni;
import java.util.Optional;
import tech.kayys.numou.identity.domain.profile.PersonProfile;
import tech.kayys.numou.identity.domain.subject.SubjectId;

/**
 * Persistence port for canonical person profiles.
 * update must perform an atomic compare-and-set on expectedVersion and fail
 * with ProfileConcurrencyException when the stored revision differs.
 */
public interface PersonProfileRepository {
    Uni<Optional<VersionedProfile<PersonProfile>>> find(SubjectId personId);
    Uni<Void> create(PersonProfile profile);
    Uni<Void> update(PersonProfile profile, long expectedVersion);
}
