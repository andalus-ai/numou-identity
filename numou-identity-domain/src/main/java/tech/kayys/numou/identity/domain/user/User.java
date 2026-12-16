package tech.kayys.numou.identity.domain.user;

import tech.kayys.numou.foundation.domain.entity.AbstractAggregateRoot;
import tech.kayys.numou.identity.domain.event.UserActivated;
import tech.kayys.numou.identity.domain.event.UserDeactivated;
import tech.kayys.numou.identity.domain.event.UserEmailChanged;
import tech.kayys.numou.identity.domain.event.UserRegistered;
import tech.kayys.numou.identity.domain.exception.UserAlreadyActiveException;
import tech.kayys.numou.identity.domain.exception.UserAlreadyDeactivatedException;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;
import tech.kayys.numou.identity.domain.valueobject.EmailAddress;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Canonical authentication subject and identity lifecycle; credentials belong to Security. */
public final class User extends AbstractAggregateRoot<UserId> {

    private final UserId id;
    private EmailAddress email;
    private DisplayName displayName;
    private UserStatus status;

    private User(UserId id, EmailAddress email, DisplayName displayName, UserStatus status) {
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.email = Objects.requireNonNull(email, "email cannot be null");
        this.displayName = Objects.requireNonNull(displayName, "displayName cannot be null");
        this.status = Objects.requireNonNull(status, "status cannot be null");
    }

    public static User register(UserId id, EmailAddress email, DisplayName displayName, Instant occurredAt) {
        var user = new User(id, email, displayName, UserStatus.PENDING_VERIFICATION);
        user.raise(new UserRegistered(UUID.randomUUID(), occurredAt, id, email.value()));
        return user;
    }

    /** Reconstitutes identity state only. Credential state is loaded through Security. */
    public static User reconstitute(UserId id, EmailAddress email, DisplayName displayName, UserStatus status) {
        return new User(id, email, displayName, status);
    }

    public void activate(Instant occurredAt) {
        if (status == UserStatus.ACTIVE) throw new UserAlreadyActiveException();
        status = UserStatus.ACTIVE;
        raise(new UserActivated(UUID.randomUUID(), occurredAt, id));
    }

    public void changeEmail(EmailAddress newEmail, Instant occurredAt) {
        Objects.requireNonNull(newEmail, "newEmail cannot be null");
        if (email.equals(newEmail)) return;
        var previous = email;
        email = newEmail;
        raise(new UserEmailChanged(UUID.randomUUID(), occurredAt, id, previous.value(), newEmail.value()));
    }

    public void deactivate(String reason, Instant occurredAt) {
        if (status == UserStatus.DEACTIVATED) throw new UserAlreadyDeactivatedException();
        status = UserStatus.DEACTIVATED;
        raise(new UserDeactivated(UUID.randomUUID(), occurredAt, id, reason));
    }

    @Override public UserId id() { return id; }
    public EmailAddress email() { return email; }
    public DisplayName displayName() { return displayName; }
    public UserStatus status() { return status; }
    public boolean isActive() { return status == UserStatus.ACTIVE; }
}
