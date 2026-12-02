package shop.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordEncoderTest {

    private final PasswordEncoder passwordEncoder =
            new PasswordConfig().passwordEncoder();

    @Test
    void shouldEncodePassword() {
        String password = "TestPassword123!";

        String hash = passwordEncoder.encode(password);

        assertNotEquals(password, hash);
        assertTrue(passwordEncoder.matches(password, hash));
    }

    @Test
    void shouldRejectIncorrectPassword() {
        String hash = passwordEncoder.encode("TestPassword123!");

        assertFalse(passwordEncoder.matches("WrongPassword", hash));
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {
        String password = "TestPassword123!";

        String firstHash = passwordEncoder.encode(password);
        String secondHash = passwordEncoder.encode(password);

        assertNotEquals(firstHash, secondHash);

        assertTrue(passwordEncoder.matches(password, firstHash));
        assertTrue(passwordEncoder.matches(password, secondHash));
    }
}