package by.rnpcmt.forecasting.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-for-jwt-unit-tests-1234567890";

    private JwtService jwtService;
    private AuthenticatedUser user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 3_600_000L);
        user = new AuthenticatedUser(7L, "analyst", "hash", "ADMIN", "ACTIVE");
    }

    @Test
    void generatesTokenWithExpectedClaims() {
        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertEquals("analyst", jwtService.extractUsername(token));
        assertEquals(7L, jwtService.extractUserId(token));
        assertEquals("ADMIN", jwtService.extractRole(token));
        assertTrue(jwtService.extractExpiration(token).after(new Date()));
    }

    @Test
    void validatesTokenForMatchingUser() {
        String token = jwtService.generateToken(user);

        assertTrue(jwtService.isTokenValid(token, user));
    }

    @Test
    void rejectsTokenForAnotherUser() {
        String token = jwtService.generateToken(user);
        AuthenticatedUser other = new AuthenticatedUser(8L, "other", "hash", "ANALYST", "ACTIVE");

        assertFalse(jwtService.isTokenValid(token, other));
    }

    @Test
    void rejectsExpiredToken() {
        JwtService expiredService = new JwtService(SECRET, -1_000L);
        String token = expiredService.generateToken(user);

        assertFalse(expiredService.isTokenValid(token, user));
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateToken(user);

        assertFalse(jwtService.isTokenValid(token + "tampered", user));
    }

    @Test
    void rejectsMalformedToken() {
        assertFalse(jwtService.isTokenValid("not-a-jwt", user));
    }
}
