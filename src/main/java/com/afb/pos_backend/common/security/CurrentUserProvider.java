package com.afb.pos_backend.common.security;

import com.afb.pos_backend.audit.Auditable;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.RoleUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Punto único para obtener el usuario autenticado y decidir a qué datos tiene acceso.
 * Un ADMIN puede acceder a todo; un USER solo a los registros que él mismo creó.
 */
@Component
public class CurrentUserProvider {

    private static final String ADMIN_AUTHORITY = "ROLE_" + RoleUser.ADMIN.name();

    public Optional<UserDetails> findCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserDetails user)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public String getCurrentUsername() {
        return findCurrentUser()
                .map(UserDetails::getUsername)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException(MessageConstant.AUTHENTICATION_ERROR));
    }

    public boolean isAdmin() {
        return findCurrentUser()
                .map(user -> user.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .anyMatch(ADMIN_AUTHORITY::equals))
                .orElse(false);
    }

    /**
     * Determina de qué usuario se deben consultar los datos.
     * El ADMIN puede consultar los de cualquier usuario; un USER solo los suyos.
     *
     * @param requestedUsername usuario solicitado (puede ser nulo o vacío para usar el actual).
     * @return el username con el que se debe filtrar.
     * @throws AccessDeniedException si un USER intenta consultar datos de otro usuario.
     */
    public String resolveOwner(String requestedUsername) {
        String currentUsername = getCurrentUsername();
        if (requestedUsername == null || requestedUsername.isBlank()) {
            return currentUsername;
        }
        if (!isAdmin() && !requestedUsername.equals(currentUsername)) {
            throw new AccessDeniedException(MessageConstant.FORBIDDEN_ERROR);
        }
        return requestedUsername;
    }

    /**
     * Indica si el usuario actual puede acceder al registro: es ADMIN o es quien lo creó.
     */
    public boolean canAccess(Auditable resource) {
        return resource != null
                && (isAdmin() || getCurrentUsername().equals(resource.getCreatedBy()));
    }
}
