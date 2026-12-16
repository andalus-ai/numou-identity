package tech.kayys.numou.identity.application.command;

import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import tech.kayys.numou.foundation.application.command.CommandHandler;
import tech.kayys.numou.foundation.application.event.EventPublisher;
import tech.kayys.numou.foundation.application.result.ApplicationError;
import tech.kayys.numou.foundation.application.transaction.UnitOfWork;
import tech.kayys.numou.foundation.domain.time.DomainClock;
import tech.kayys.numou.identity.application.port.UserRepository;
import tech.kayys.numou.identity.domain.user.User;
import tech.kayys.numou.identity.domain.user.UserId;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;
import tech.kayys.numou.identity.domain.valueobject.EmailAddress;
import tech.kayys.numou.security.domain.authentication.CredentialSubjectId;
import tech.kayys.numou.security.domain.authentication.PasswordCredential;
import tech.kayys.numou.security.spi.port.PasswordCredentialPort;
import tech.kayys.numou.security.spi.port.PasswordCredentialStorePort;

import java.util.Arrays;
import java.util.Objects;

public final class RegisterUserCommandHandler implements CommandHandler<RegisterUserCommand, UserId> {
    private final UserRepository userRepository;
    private final PasswordCredentialPort passwordCredentialPort;
    private final PasswordCredentialStorePort credentialStore;
    private final EventPublisher eventPublisher;
    private final UnitOfWork unitOfWork;
    private final DomainClock clock;

    public RegisterUserCommandHandler(
            UserRepository userRepository,
            PasswordCredentialPort passwordCredentialPort,
            PasswordCredentialStorePort credentialStore,
            EventPublisher eventPublisher,
            UnitOfWork unitOfWork,
            DomainClock clock
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.passwordCredentialPort = Objects.requireNonNull(passwordCredentialPort);
        this.credentialStore = Objects.requireNonNull(credentialStore);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.unitOfWork = Objects.requireNonNull(unitOfWork);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public Uni<UserId> handle(RegisterUserCommand command) {
        var email = EmailAddress.of(command.email());

        // Avoid expensive KDF work for the common duplicate-email case.
        return unitOfWork.execute(() -> userRepository.findByEmail(email))
                .chain(existing -> {
                    if (existing.isPresent()) return duplicateEmail();
                    char[] candidate = command.rawPassword().toCharArray();
                    return Uni.createFrom().item(() -> {
                                try {
                                    return passwordCredentialPort.hash(candidate);
                                } finally {
                                    Arrays.fill(candidate, '\0');
                                }
                            })
                            .runSubscriptionOn(Infrastructure.getDefaultWorkerPool());
                })
                .chain(passwordHash -> unitOfWork.execute(() ->
                        userRepository.findByEmail(email).chain(existing -> {
                            if (existing.isPresent()) return duplicateEmail();

                            var now = clock.now();
                            var user = User.register(UserId.newId(), email,
                                    DisplayName.of(command.displayName()), now);
                            var credential = PasswordCredential.create(
                                    CredentialSubjectId.of(user.id().value()), passwordHash, now);

                            return userRepository.save(user)
                                    .chain(ignored -> credentialStore.create(credential))
                                    .chain(ignored -> eventPublisher.publish(user.pullDomainEvents()))
                                    .replaceWith(user.id());
                        })
                ));
    }

    private static <T> Uni<T> duplicateEmail() {
        return Uni.createFrom().failure(ApplicationError.of(
                "EMAIL_ALREADY_IN_USE", "An account with this email already exists").toException());
    }
}
