package com.afb.pos_backend.authentication.service;

import com.afb.pos_backend.common.dto.RoleUser;
import com.afb.pos_backend.user.persistence.entity.User;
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

        assertThat(jwtService.matchesCurrentPassword(token, user)).isTrue();
    }

    @Test
    @DisplayName("Cambiar la contraseña invalida el token y el refresh token emitidos antes.")
    void testTokensIssuedBeforePasswordChangeAreRejected() {
        String token = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));

        assertThat(jwtService.matchesCurrentPassword(token, user)).isFalse();
        assertThat(jwtService.matchesCurrentPassword(refreshToken, user)).isFalse();
    }

    @Test
    @DisplayName("Un token emitido en el mismo segundo pero antes del cambio también se invalida.")
    void testTokenIssuedSameSecondBeforeChangeIsRejected() {
        Instant firstChange = Instant.now().truncatedTo(ChronoUnit.SECONDS).plusMillis(100);
        user.setPasswordChangedAt(firstChange);
        String tokenBeforeSecondChange = jwtService.generateToken(user);

        // Segundo cambio, en el mismo segundo que el anterior.
        user.setPasswordChangedAt(firstChange.plusMillis(500));

        assertThat(jwtService.matchesCurrentPassword(tokenBeforeSecondChange, user)).isFalse();
    }

    @Test
    @DisplayName("Los tokens emitidos después del cambio son válidos de inmediato.")
    void testTokenIssuedAfterChangeIsValid() {
        user.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        String token = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        assertThat(jwtService.matchesCurrentPassword(token, user)).isTrue();
        assertThat(jwtService.matchesCurrentPassword(refreshToken, user)).isTrue();
    }
}
