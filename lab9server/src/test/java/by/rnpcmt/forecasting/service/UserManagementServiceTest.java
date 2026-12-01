package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import by.rnpcmt.forecasting.exception.BusinessRuleException;
import by.rnpcmt.forecasting.exception.ConflictException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserManagementServiceTest {

    private static final String VALID_PASSWORD = "Password1!";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuditService auditService;

    private UserManagementService service;

    @BeforeEach
    void setUp() {
        service = new UserManagementService(userRepository, passwordEncoder, auditService);
    }

    @Test
    void findAllReturnsRepositoryOrder() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findAllByOrderByLoginAsc()).thenReturn(List.of(user));

        assertEquals(List.of(user), service.findAll());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void createSavesUserAndWritesAudit() {
        when(userRepository.existsByLogin("new")).thenReturn(false);
        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn("encoded");
        when(userRepository.save(any(UserData.class))).thenAnswer(invocation -> {
            UserData saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        UserData result = service.create("new", VALID_PASSWORD, "ANALYST", "new@example.com",
                "Ivan", "Ivanov", "Ivanovich", 1L, "admin");

        assertEquals(5L, result.getId());
        assertEquals("new", result.getLogin());
        assertEquals("encoded", result.getPasswordHash());
        assertEquals("ANALYST", result.getRole());
        assertEquals("ACTIVE", result.getStatus());
        assertNotNull(result.getRegistrationDate());
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_CREATE"), eq("User"),
                eq(5L), contains("new"));
    }

    @Test
    void createRejectsBlankLogin() {
        assertThrows(InvalidParametersException.class, () ->
                service.create(" ", VALID_PASSWORD, "ANALYST", "a@b.c",
                        null, null, null, 1L, "admin"));
    }

    @Test
    void createRejectsDuplicateLogin() {
        when(userRepository.existsByLogin("admin")).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                service.create("admin", VALID_PASSWORD, "ANALYST", "a@b.c",
                        null, null, null, 1L, "admin"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void createRejectsWeakPassword() {
        when(userRepository.existsByLogin("new")).thenReturn(false);

        assertThrows(InvalidParametersException.class, () ->
                service.create("new", "weak", "ANALYST", "a@b.c",
                        null, null, null, 1L, "admin"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void createRejectsUnknownRole() {
        when(userRepository.existsByLogin("new")).thenReturn(false);

        assertThrows(InvalidParametersException.class, () ->
                service.create("new", VALID_PASSWORD, "SUPERUSER", "a@b.c",
                        null, null, null, 1L, "admin"));
    }

    @Test
    void createRejectsBlankEmail() {
        when(userRepository.existsByLogin("new")).thenReturn(false);

        assertThrows(InvalidParametersException.class, () ->
                service.create("new", VALID_PASSWORD, "ANALYST", " ",
                        null, null, null, 1L, "admin"));
    }

    @Test
    void updateChangesProfileFields() {
        UserData user = user(3L, "analyst", "ANALYST", "ACTIVE");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserData result = service.update(3L, "new@example.com", "Petr", "Petrov", "Petrovich",
                1L, "admin");

        assertEquals("new@example.com", result.getEmail());
        assertEquals("Petr", result.getFirstName());
        assertEquals("Petrov", result.getLastName());
        assertEquals("Petrovich", result.getPatronymic());
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_UPDATE"), eq("User"),
                eq(3L), anyString());
    }

    @Test
    void updateRejectsBlankEmail() {
        UserData user = user(3L, "analyst", "ANALYST", "ACTIVE");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        assertThrows(InvalidParametersException.class, () ->
                service.update(3L, " ", null, null, null, 1L, "admin"));
    }

    @Test
    void changeRoleRejectsSelfDemotion() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(BusinessRuleException.class, () ->
                service.changeRole(1L, "ANALYST", 1L, "admin"));
    }

    @Test
    void changeRoleRejectsDemotionOfLastAdmin() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.countByRoleAndStatus("ADMIN", "ACTIVE")).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () ->
                service.changeRole(1L, "ANALYST", 2L, "other-admin"));
    }

    @Test
    void changeRoleUpdatesRoleWhenAnotherAdminExists() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.countByRoleAndStatus("ADMIN", "ACTIVE")).thenReturn(2L);
        when(userRepository.save(user)).thenReturn(user);

        UserData result = service.changeRole(1L, "ANALYST", 2L, "other-admin");

        assertEquals("ANALYST", result.getRole());
        verify(auditService).log(eq(2L), eq("other-admin"), eq("USER_ROLE_CHANGE"),
                eq("User"), eq(1L), anyString());
    }

    @Test
    void resetPasswordValidatesAndSavesHash() {
        UserData user = user(3L, "analyst", "ANALYST", "ACTIVE");
        when(passwordEncoder.encode("Newpass1!")).thenReturn("new-hash");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        service.resetPassword(3L, "Newpass1!", 1L, "admin");

        assertEquals("new-hash", user.getPasswordHash());
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_PASSWORD_RESET"),
                eq("User"), eq(3L), anyString());
    }

    @Test
    void resetPasswordRejectsWeakPasswordBeforeLookup() {
        assertThrows(InvalidParametersException.class, () ->
                service.resetPassword(3L, "weak", 1L, "admin"));
        verify(userRepository, never()).findById(any());
    }

    @Test
    void blockAlreadyBlockedUserReturnsWithoutSaving() {
        UserData user = user(4L, "blocked", "ANALYST", "BLOCKED");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));

        assertSame(user, service.block(4L, 1L, "admin"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void blockRejectsLastAdmin() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.countByRoleAndStatus("ADMIN", "ACTIVE")).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> service.block(1L, 2L, "other"));
    }

    @Test
    void blockSetsBlockedStatus() {
        UserData user = user(4L, "analyst", "ANALYST", "ACTIVE");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserData result = service.block(4L, 1L, "admin");

        assertEquals("BLOCKED", result.getStatus());
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_BLOCK"), eq("User"),
                eq(4L), anyString());
    }

    @Test
    void unblockSetsActiveStatus() {
        UserData user = user(4L, "analyst", "ANALYST", "BLOCKED");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserData result = service.unblock(4L, 1L, "admin");

        assertEquals("ACTIVE", result.getStatus());
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_UNBLOCK"), eq("User"),
                eq(4L), anyString());
    }

    @Test
    void deleteRejectsLastAdmin() {
        UserData user = user(1L, "admin", "ADMIN", "ACTIVE");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.countByRoleAndStatus("ADMIN", "ACTIVE")).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> service.delete(1L, 2L, "other"));
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteRejectsUserWithLinkedData() {
        UserData user = user(4L, "analyst", "ANALYST", "ACTIVE");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));
        doThrow(new DataIntegrityViolationException("fk")).when(userRepository).flush();

        assertThrows(BusinessRuleException.class, () -> service.delete(4L, 1L, "admin"));
        verify(userRepository).delete(user);
        verify(auditService, never()).log(any(), any(), any(), any(), any(), any());
    }

    @Test
    void deleteRemovesUserAndWritesAudit() {
        UserData user = user(4L, "analyst", "ANALYST", "ACTIVE");
        when(userRepository.findById(4L)).thenReturn(Optional.of(user));

        service.delete(4L, 1L, "admin");

        verify(userRepository).delete(user);
        verify(userRepository).flush();
        ArgumentCaptor<String> details = ArgumentCaptor.forClass(String.class);
        verify(auditService).log(eq(1L), eq("admin"), eq("USER_DELETE"), eq("User"),
                eq(4L), details.capture());
        assertEquals(true, details.getValue().contains("analyst"));
    }

    private UserData user(Long id, String login, String role, String status) {
        UserData user = new UserData();
        user.setId(id);
        user.setLogin(login);
        user.setRole(role);
        user.setStatus(status);
        user.setPasswordHash("hash");
        return user;
    }
}
