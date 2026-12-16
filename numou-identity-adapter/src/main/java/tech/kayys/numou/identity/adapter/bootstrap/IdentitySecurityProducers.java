package tech.kayys.numou.identity.adapter.bootstrap;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import tech.kayys.numou.security.password.argon2.Argon2idPasswordCredentialAdapter;
import tech.kayys.numou.security.password.argon2.MigratingPasswordCredentialAdapter;
import tech.kayys.numou.security.password.bcrypt.BCryptPasswordCredentialAdapter;
import tech.kayys.numou.security.spi.port.PasswordCredentialPort;

/** Runtime composition for Security-owned password policy implementations. */
@ApplicationScoped
public class IdentitySecurityProducers {
    @Produces
    @ApplicationScoped
    public PasswordCredentialPort passwordCredentialPort() {
        return new MigratingPasswordCredentialAdapter(
                new Argon2idPasswordCredentialAdapter(),
                new BCryptPasswordCredentialAdapter(12)
        );
    }
}
