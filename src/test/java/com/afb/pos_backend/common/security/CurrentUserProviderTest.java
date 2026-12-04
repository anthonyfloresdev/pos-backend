package com.afb.pos_backend.common.security;

import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.common.dto.RoleUser;
import com.afb.pos_backend.user.persistence.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CurrentUserProviderTest {

    private final CurrentUserProvider currentUser = new CurrentUserProvider();

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(String username, RoleUser role) {
        User user = new User();
        user.setUsername(username);
        user.setRole(role);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    private Client clientCreatedBy(String username) {
        Client client = new Client();
        client.setCreatedBy(username);
        return client;
    }

    @Test
    @DisplayName("Debería lanzar una excepción de autenticación si no hay usuario autenticado.")
    void testGetCurrentUsernameWithoutAuthentication() {
        assertThat(currentUser.findCurrentUser()).isEmpty();
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUser::getCurrentUsername);
    }

    @Test
    @DisplayName("Debería resolver el usuario actual cuando no se indica un usuario.")
    void testResolveOwnerWithoutRequestedUser() {
        authenticate("cajero", RoleUser.USER);

        assertThat(currentUser.resolveOwner(null)).isEqualTo("cajero");
        assertThat(currentUser.resolveOwner(" ")).isEqualTo("cajero");
    }

    @Test
    @DisplayName("Un USER debería poder consultar sus propios datos.")
    void testResolveOwnerSameUser() {
        authenticate("cajero", RoleUser.USER);

        assertThat(currentUser.resolveOwner("cajero")).isEqualTo("cajero");
    }

    @Test
    @DisplayName("Un USER no debería poder consultar los datos de otro usuario.")
    void testResolveOwnerOtherUserForbidden() {
        authenticate("cajero", RoleUser.USER);

        assertThrows(AccessDeniedException.class, () -> currentUser.resolveOwner("otro"));
    }

    @Test
    @DisplayName("Un ADMIN debería poder consultar los datos de cualquier usuario.")
    void testResolveOwnerAdmin() {
        authenticate("admin", RoleUser.ADMIN);

        assertThat(currentUser.isAdmin()).isTrue();
        assertThat(currentUser.resolveOwner("cajero")).isEqualTo("cajero");
    }

    @Test
    @DisplayName("Un USER solo debería tener acceso a los registros que creó.")
    void testCanAccessUser() {
        authenticate("cajero", RoleUser.USER);

        assertThat(currentUser.canAccess(clientCreatedBy("cajero"))).isTrue();
        assertThat(currentUser.canAccess(clientCreatedBy("otro"))).isFalse();
        assertThat(currentUser.canAccess(null)).isFalse();
    }

    @Test
    @DisplayName("Un ADMIN debería tener acceso a cualquier registro.")
    void testCanAccessAdmin() {
        authenticate("admin", RoleUser.ADMIN);

        assertThat(currentUser.canAccess(clientCreatedBy("cajero"))).isTrue();
    }
}
