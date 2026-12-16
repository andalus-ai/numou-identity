package tech.kayys.numou.identity.application.command;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.foundation.application.result.ApplicationErrorException;
import tech.kayys.numou.foundation.testing.time.FixedDomainClock;
import tech.kayys.numou.identity.application.support.InMemoryUserRepository;
import tech.kayys.numou.identity.application.support.PassthroughUnitOfWork;
import tech.kayys.numou.identity.application.support.RecordingEventPublisher;
import tech.kayys.numou.security.domain.authentication.CredentialSubjectId;
import tech.kayys.numou.security.domain.authentication.PasswordCredential;
import tech.kayys.numou.security.domain.authentication.PasswordHash;
import tech.kayys.numou.security.spi.port.PasswordCredentialPort;
import tech.kayys.numou.security.spi.port.PasswordCredentialStorePort;
import io.smallrye.mutiny.Uni;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RegisterUserCommandHandlerTest {
    private final InMemoryUserRepository repository = new InMemoryUserRepository();
    private final RecordingEventPublisher eventPublisher = new RecordingEventPublisher();
    private final InMemoryCredentialStore credentialStore = new InMemoryCredentialStore();
    private final PasswordCredentialPort passwordPort = new PasswordCredentialPort() {
        @Override public PasswordHash hash(char[] rawPassword) {
            return new PasswordHash("test$" + new String(rawPassword));
        }
        @Override public boolean verify(char[] candidate, PasswordHash existingHash) {
            return existingHash.encoded().equals("test$" + new String(candidate));
        }
        @Override public boolean needsRehash(PasswordHash existingHash) { return false; }
    };
    private final RegisterUserCommandHandler handler = new RegisterUserCommandHandler(
            repository, passwordPort, credentialStore, eventPublisher,
            new PassthroughUnitOfWork(), FixedDomainClock.at(Instant.parse("2026-01-01T00:00:00Z")));

    @Test
    void registersUserAndStoresCredentialUnderSameStableSubjectId() {
        var userId = handler.handle(new RegisterUserCommand("jane@example.com", "s3cret", "Jane Doe"))
                .await().indefinitely();

        assertNotNull(userId);
        assertEquals(1, eventPublisher.published().size());
        assertEquals("identity.user.registered", eventPublisher.published().get(0).eventType());
        var credential = credentialStore.findBySubjectId(CredentialSubjectId.of(userId.value()))
                .await().indefinitely();
        assertTrue(credential.isPresent());
        assertEquals("test$s3cret", credential.orElseThrow().passwordHash().encoded());
        assertEquals(0, credential.orElseThrow().version());
    }

    @Test
    void rejectsDuplicateEmailWithoutCreatingAnotherCredential() {
        handler.handle(new RegisterUserCommand("jane@example.com", "s3cret", "Jane Doe"))
                .await().indefinitely();
        var duplicate = new RegisterUserCommand("jane@example.com", "another", "Jane Impostor");
        var exception = assertThrows(ApplicationErrorException.class,
                () -> handler.handle(duplicate).await().indefinitely());
        assertEquals("EMAIL_ALREADY_IN_USE", exception.error().code());
        assertEquals(1, credentialStore.credentials.size());
    }

    private static final class InMemoryCredentialStore implements PasswordCredentialStorePort {
        private final Map<UUID, PasswordCredential> credentials = new HashMap<>();

        @Override public Uni<Optional<PasswordCredential>> findBySubjectId(CredentialSubjectId subjectId) {
            return Uni.createFrom().item(Optional.ofNullable(credentials.get(subjectId.value())));
        }

        @Override public Uni<Void> create(PasswordCredential credential) {
            return Uni.createFrom().voidItem().invoke(() -> {
                if (credentials.putIfAbsent(credential.subjectId().value(), credential) != null) {
                    throw new IllegalStateException("credential already exists");
                }
            });
        }

        @Override public Uni<Boolean> replaceHashIfVersion(CredentialSubjectId subjectId, long expectedVersion,
                                                           PasswordHash replacement, Instant updatedAt) {
            var current = credentials.get(subjectId.value());
            if (current == null || current.version() != expectedVersion) return Uni.createFrom().item(false);
            credentials.put(subjectId.value(), new PasswordCredential(subjectId, replacement,
                    expectedVersion + 1, current.createdAt(), updatedAt));
            return Uni.createFrom().item(true);
        }
    }
}
