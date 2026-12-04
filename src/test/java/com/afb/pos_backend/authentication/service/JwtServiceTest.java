package com.afb.pos_backend.authentication.service;

import com.afb.pos_backend.common.dto.RoleUser;
import com.afb.pos_backend.user.persistence.entity.User;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setup() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "SECRET_KEY", "clave-de-prueba-con-al-menos-256-bits-para-hmac-sha");
        user = new User();
        user.setUsername("test.user");
        user.setCompleteName("Test User");
        user.setRole(RoleUser.USER);
    }

    @Test
    @DisplayName("Si nunca se cambió la contraseña, el token es válido.")
    void testTokenValidWithoutPasswordChange() {
        String token = jwtService.generateToken(user);

        assertThat(jwtService.isIssuedAfterPasswordChange(token, user)).isTrue();
    }

    @Test
    @DisplayName("Un token emitido antes del cambio de contraseña deja de ser válido.")
    void testTokenIssuedBeforePasswordChangeIsRejected() {
        String token = jwtService.generateToken(user);
        Instant issuedAt = jwtService.extractClaim(token, Claims::getIssuedAt).toInstant();
        user.setPasswordChangedAt(issuedAt.plusSeconds(1));

        assertThat(jwtService.isIssuedAfterPasswordChange(token, user)).isFalse();
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setPasswordChangedAt(jwtService.extractClaim(refreshToken, Claims::getIssuedAt).toInstant().plusSeconds(1));
        assertThat(jwtService.isIssuedAfterPasswordChange(refreshToken, user)).isFalse();
    }

    @Test
    @DisplayName("Un token emitido en el mismo segundo del cambio sigue siendo válido.")
    void testTokenIssuedSameSecondAsPasswordChangeIsValid() {
        // El cambio ocurre a mitad de un segundo; el token guarda la emisión sin milisegundos.
        Instant change = Instant.now().truncatedTo(ChronoUnit.SECONDS).plusMillis(700);
        user.setPasswordChangedAt(change);
        String token = jwtService.generateToken(user);

        assertThat(jwtService.isIssuedAfterPasswordChange(token, user)).isTrue();
    }
}
