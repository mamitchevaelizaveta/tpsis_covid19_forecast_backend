package by.rnpcmt.forecasting.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticatedUserTest {

    @Test
    void exposesUserDetailsForActiveUser() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "admin", "hash", "ADMIN", "ACTIVE");

        assertEquals(1L, user.getId());
        assertEquals("admin", user.getUsername());
        assertEquals("hash", user.getPassword());
        assertEquals("ADMIN", user.getRole());
        assertEquals("ACTIVE", user.getStatus());
        assertTrue(user.isEnabled());
        assertTrue(user.isAccountNonLocked());
        assertTrue(user.isAccountNonExpired());
        assertTrue(user.isCredentialsNonExpired());

        List<String> authorities = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertEquals(List.of("ROLE_ADMIN"), authorities);
    }

    @Test
    void blockedUserIsDisabledAndLocked() {
        AuthenticatedUser user = new AuthenticatedUser(2L, "analyst", "hash", "ANALYST", "BLOCKED");

        assertFalse(user.isEnabled());
        assertFalse(user.isAccountNonLocked());
    }
}
