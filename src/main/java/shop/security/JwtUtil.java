package shop.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;

@Component
public class JwtUtil {

    private final RSAPublicKey publicKey;
    private final JwtEncoder jwtEncoder;

    public JwtUtil(KeyPair keyPair) {
        this.publicKey = (RSAPublicKey) keyPair.getPublic();

        this.jwtEncoder = NimbusJwtEncoder.withKeyPair(
                publicKey,
                (RSAPrivateKey) keyPair.getPrivate()
        ).build();
    }

    public String generateToken(Authentication authentication) {

        if (!authentication.isAuthenticated()) {
            throw new IllegalArgumentException(
                    "Authentication required");
        }

        Instant now = Instant.now();

        String role = authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .findFirst()
                .orElseThrow()
                .substring("ROLE_".length());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("online-shop")
                .subject(authentication.getName())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("role", role)
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(claims)
        ).getTokenValue();
    }

    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey(publicKey)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer("online-shop"));

        return decoder;
    }
}