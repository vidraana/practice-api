package shop.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() throws NoSuchAlgorithmException {
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        KeyPair keyPair = generator.generateKeyPair();

        jwtUtil = new JwtUtil(keyPair);
        jwtDecoder = jwtUtil.jwtDecoder();
    }

    @Test
    void shouldGenerateValidToken() {
        String token = jwtUtil.generateToken(
                authentication("CUSTOMER"));

        Jwt jwt = jwtDecoder.decode(token);

        assertEquals("customer", jwt.getSubject());
        assertEquals("CUSTOMER", jwt.getClaimAsString("role"));
        assertEquals("online-shop", jwt.getClaimAsString("iss"));
    }

    @Test
    void shouldSetCorrectExpiration() {
        String token = jwtUtil.generateToken(
                authentication("CUSTOMER"));

        Jwt jwt = jwtDecoder.decode(token);

        assertNotNull(jwt.getIssuedAt());
        assertNotNull(jwt.getExpiresAt());

        long lifetime = Duration.between(
                jwt.getIssuedAt(),
                jwt.getExpiresAt()
        ).toSeconds();

        assertEquals(3600, lifetime);
    }

    @Test
    void shouldRejectTokenSignedWithDifferentKey()
            throws NoSuchAlgorithmException {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        JwtUtil otherJwtUtil =
                new JwtUtil(generator.generateKeyPair());

        String token = otherJwtUtil.generateToken(
                authentication("ADMIN"));

        assertThrows(JwtException.class,
                () -> jwtDecoder.decode(token));
    }

    @Test
    void shouldRejectUnauthenticatedUser() {
        Authentication authentication =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        "customer", "password");

        assertThrows(IllegalArgumentException.class,
                () -> jwtUtil.generateToken(authentication));
    }

    private Authentication authentication(String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                "customer",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }
}