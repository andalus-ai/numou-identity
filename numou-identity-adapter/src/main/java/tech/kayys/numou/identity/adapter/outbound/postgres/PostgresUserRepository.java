package tech.kayys.numou.identity.adapter.outbound.postgres;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import tech.kayys.numou.foundation.application.page.Page;
import tech.kayys.numou.foundation.application.page.PageRequest;
import tech.kayys.numou.identity.application.port.UserRepository;
import tech.kayys.numou.identity.domain.user.User;
import tech.kayys.numou.identity.domain.user.UserId;
import tech.kayys.numou.identity.domain.user.UserStatus;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;
import tech.kayys.numou.identity.domain.valueobject.EmailAddress;

import java.util.Optional;

/** Persistence mapping for the Identity-owned user aggregate only. */
@ApplicationScoped
public class PostgresUserRepository implements UserRepository {
    @Override
    public Uni<Optional<User>> findById(UserId id) {
        return UserEntity.<UserEntity>findById(id.value())
                .map(entity -> Optional.ofNullable(entity).map(this::toDomain));
    }

    @Override
    public Uni<Optional<User>> findByEmail(EmailAddress email) {
        return UserEntity.<UserEntity>find("email", email.value()).firstResult()
                .map(entity -> Optional.ofNullable(entity).map(this::toDomain));
    }

    @Override
    public Uni<Page<User>> findAll(PageRequest pageRequest) {
        var query = UserEntity.<UserEntity>findAll();
        return query.page(pageRequest.page(), pageRequest.size()).list()
                .chain(entities -> query.count().map(total -> Page.of(
                        entities.stream().map(this::toDomain).toList(), total, pageRequest)));
    }

    @Override
    public Uni<Void> save(User user) {
        return UserEntity.<UserEntity>findById(user.id().value()).chain(existing -> {
            var entity = existing != null ? existing : new UserEntity();
            entity.id = user.id().value();
            entity.email = user.email().value();
            entity.displayName = user.displayName().value();
            entity.status = user.status().name();
            return Panache.getSession().chain(session -> session.persist(entity));
        });
    }

    private User toDomain(UserEntity entity) {
        return User.reconstitute(UserId.of(entity.id), EmailAddress.of(entity.email),
                DisplayName.of(entity.displayName), UserStatus.valueOf(entity.status));
    }
}
