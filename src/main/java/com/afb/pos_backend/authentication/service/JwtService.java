package com.afb.pos_backend.authentication.service;

import com.afb.pos_backend.user.persistence.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {
    @Value("${app.secret-key}")
    private String SECRET_KEY;

    public String generateToken(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("completeName", user.getCompleteName());
        extraClaims.put("role", user.getRole().name());
        Date issueAt = new Date(System.currentTimeMillis());
        long EXPIRATION_TOKEN_IN_MINUTES = 15L;
        Date expiration = new Date((60 * 1000 * EXPIRATION_TOKEN_IN_MINUTES) + issueAt.getTime());
        return Jwts.builder()
                .header()
                .add("typ", "JWT")
                .and()
                .subject(user.getUsername())
                .claims(extraClaims)
                .issuedAt(issueAt)
                .expiration(expiration)
                .signWith(generateKey())
                .compact();
    }

    public String generateRefreshToken(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("completeName", user.getCompleteName());
        extraClaims.put("role", user.getRole().name());
        Date issueAt = new Date(System.currentTimeMillis());
        long EXPIRATION_REFRESH_TOKEN_IN_DAYS = 7L;
        Date expiration = new Date((1000L * 60 * 60 * 24 * EXPIRATION_REFRESH_TOKEN_IN_DAYS) + issueAt.getTime());
        return Jwts.builder()
                .header()
                .add("typ", "JWT")
                .and()
                .subject(user.getUsername())
                .claims(extraClaims)
                .issuedAt(issueAt)
                .expiration(expiration)
                .signWith(generateKey())
                .compact();
    }

    private SecretKey generateKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes());
    }

    public String extractUsername(String jwt) {
        return extractAllClaims(jwt).getSubject();
    }

    private Claims extractAllClaims(String jwt) {
        return Jwts
                .parser()
                .verifyWith(generateKey())
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }

    public boolean isTokenValid(String token, String username) {
        final String extractedUsername = extractUsername(token);
        return (username.equals(extractedUsername)) && !isTokenExpired(token);
    }

    /**
     * Indica si el token se emitió después del último cambio de contraseña del usuario.
     * El token guarda la hora de emisión en segundos, por eso el cambio se compara truncado a
     * segundos: así los tokens emitidos en el mismo segundo del cambio (al volver a iniciar sesión)
     * siguen siendo válidos.
     */
    public boolean isIssuedAfterPasswordChange(String token, User user) {
        Instant passwordChangedAt = user.getPasswordChangedAt();
        if (passwordChangedAt == null) {
            return true;
        }
        Date issuedAt = extractClaim(token, Claims::getIssuedAt);
        return issuedAt != null && !issuedAt.toInstant().isBefore(passwordChangedAt.truncatedTo(ChronoUnit.SECONDS));
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = Jwts.parser()
                .verifyWith(generateKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claimsResolver.apply(claims);
    }

}
