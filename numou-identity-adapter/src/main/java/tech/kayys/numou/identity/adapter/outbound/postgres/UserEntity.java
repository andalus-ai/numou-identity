package tech.kayys.numou.identity.adapter.outbound.postgres;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.UUID;

/** Identity-owned persistence row. Password credentials are stored by Security. */
@Entity
@Table(name = "identity_users")
public class UserEntity extends PanacheEntityBase {
    @Id public UUID id;
    @Column(nullable = false, unique = true) public String email;
    @Column(name = "display_name", nullable = false) public String displayName;
    @Column(nullable = false) public String status;
    @Version @Column(nullable = false) public long version;
}
