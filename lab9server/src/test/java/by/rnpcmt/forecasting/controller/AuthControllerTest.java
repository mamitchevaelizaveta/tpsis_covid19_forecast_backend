package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.model.AuthRequestDto;
import by.rnpcmt.forecasting.controller.model.AuthResponseDto;
import by.rnpcmt.forecasting.controller.model.RegisterRequestDto;
import by.rnpcmt.forecasting.controller.model.UserDto;
import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import by.rnpcmt.forecasting.exception.ForbiddenException;
import by.rnpcmt.forecasting.exception.UnauthorizedException;
import by.rnpcmt.forecasting.security.AuthenticatedUser;
import by.rnpcmt.forecasting.security.JwtService;
import by.rnpcmt.forecasting.service.UserManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserManagementService userManagementService;
    @Mock
    private Authentication authentication;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authenticationManager, jwtService, userRepository,
                userManagementService);
    }

    @Test
    void loginReturnsTokenAndUpdatesLastLogin() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "admin", "hash", "ADMIN", "ACTIVE");
        UserData user = user("admin", "ADMIN", "ACTIVE");
        user.setLastName("Ivanov");
        user.setFirstName("Ivan");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(principal)).thenReturn("jwt-token");

        ResponseEntity<AuthResponseDto> response = controller.authLoginPost(
                new AuthRequestDto("admin", "Admin123!"));

        assertEquals(200, response.getStatusCode().value());
        assertEquals("jwt-token", response.getBody().getToken());
        assertEquals("Ivanov Ivan", response.getBody().getFullName());
        assertEquals(AuthResponseDto.RoleEnum.ADMIN, response.getBody().getRole());
        assertNotNull(user.getLastLoginDate());
        verify(userRepository).save(user);
    }

    @Test
    void loginReturnsLoginWhenNameIsMissing() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "admin", "hash", "ADMIN", "ACTIVE");
        UserData user = user("admin", "ADMIN", "ACTIVE");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findByLogin("admin")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(principal)).thenReturn("jwt-token");

        ResponseEntity<AuthResponseDto> response = controller.authLoginPost(
                new AuthRequestDto("admin", "Admin123!"));

        assertEquals("admin", response.getBody().getFullName());
    }

    @Test
    void loginMapsDisabledUserToForbidden() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new DisabledException("disabled"));

        assertThrows(ForbiddenException.class, () -> controller.authLoginPost(
                new AuthRequestDto("admin", "Admin123!")));
    }

    @Test
    void loginMapsLockedUserToForbidden() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new LockedException("locked"));

        assertThrows(ForbiddenException.class, () -> controller.authLoginPost(
                new AuthRequestDto("admin", "Admin123!")));
    }

    @Test
    void loginMapsBadCredentialsToUnauthorized() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThrows(UnauthorizedException.class, () -> controller.authLoginPost(
                new AuthRequestDto("admin", "wrong")));
    }

    @Test
    void loginFailsWhenPrincipalUserDisappeared() {
        AuthenticatedUser principal = new AuthenticatedUser(1L, "admin", "hash", "ADMIN", "ACTIVE");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(userRepository.findByLogin("admin")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> controller.authLoginPost(
                new AuthRequestDto("admin", "Admin123!")));
    }

    @Test
    void registerCreatesAnalystViaManagementService() {
        RegisterRequestDto request = new RegisterRequestDto("new", "Password1!", "new@example.com");
        request.setFirstName("Petr");
        request.setLastName("Petrov");
        request.setPatronymic("Petrovich");
        UserData created = user("new", "ANALYST", "ACTIVE");
        created.setId(11L);
        created.setEmail("new@example.com");
        when(userManagementService.create(eq("new"), eq("Password1!"), eq("ANALYST"),
                eq("new@example.com"), eq("Petr"), eq("Petrov"), eq("Petrovich"),
                isNull(), eq("self-registration"))).thenReturn(created);

        ResponseEntity<UserDto> response = controller.authRegisterPost(request);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(11L, response.getBody().getId());
        assertEquals("new", response.getBody().getLogin());
        assertEquals(UserDto.RoleEnum.ANALYST, response.getBody().getRole());
        verify(userManagementService).create(eq("new"), eq("Password1!"), eq("ANALYST"),
                eq("new@example.com"), eq("Petr"), eq("Petrov"), eq("Petrovich"),
                isNull(), eq("self-registration"));
    }

    private UserData user(String login, String role, String status) {
        UserData user = new UserData();
        user.setId(1L);
        user.setLogin(login);
        user.setRole(role);
        user.setStatus(status);
        user.setEmail(login + "@example.com");
        return user;
    }
}
