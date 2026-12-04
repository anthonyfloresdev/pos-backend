package com.afb.pos_backend.user.persistence.entity;

import com.afb.pos_backend.audit.Auditable;
import com.afb.pos_backend.common.dto.RoleUser;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users", schema = "pos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User extends Auditable implements UserDetails {

    @Id
    @Column(name = "user_id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "username", unique = true)
    private String username;

    @Column(name = "complete_name")
    private String completeName;

    @Column(name = "password")
    private String password;

    @Column(name = "user_role")
    @Enumerated(EnumType.STRING)
    private RoleUser role;

    @Column(name = "active")
    private Boolean active;

    /**
     * Momento del último cambio de contraseña, en milisegundos. Cada token guarda el valor vigente al
     * emitirse; si no coincide con este, el token deja de ser válido. Así cambiar la contraseña cierra
     * las sesiones abiertas en otros dispositivos. Nulo si nunca se cambió.
     */
    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (this.role == null) return null;
        return List.of(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
    }

    @Override
    public String getPassword() {
        return this.password;
    }

    @Override
    public String getUsername() {
        return this.username;
    }

    // Un usuario borrado lógicamente (active = false) no puede autenticarse.
    // Se considera activo cuando el valor es nulo para no bloquear registros antiguos.
    @Override
    public boolean isEnabled() {
        return !Boolean.FALSE.equals(this.active);
    }

    @PrePersist
    protected void onCreate() {
        if (this.active == null) {
            this.active = true;
        }
        this.role = RoleUser.USER;
    }

}
