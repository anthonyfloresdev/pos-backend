package com.afb.pos_backend.audit;

import com.afb.pos_backend.common.security.CurrentUserProvider;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("auditorAware")
@AllArgsConstructor
public class AuditorAwareImpl implements AuditorAware<String> {

    // Autor de los registros creados sin usuario autenticado (por ejemplo los datos iniciales de sql/init.sql).
    public static final String SYSTEM_AUDITOR = "SYSTEM";

    private final CurrentUserProvider currentUser;

    @Override
    public Optional<String> getCurrentAuditor() {
        return Optional.of(currentUser.findCurrentUser()
                .map(UserDetails::getUsername)
                .orElse(SYSTEM_AUDITOR));
    }
}
