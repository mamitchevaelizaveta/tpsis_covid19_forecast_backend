package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import by.rnpcmt.forecasting.exception.BusinessRuleException;
import by.rnpcmt.forecasting.exception.ConflictException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.exception.ResourceNotFoundException;
import by.rnpcmt.forecasting.security.PasswordPolicy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class UserManagementService {

    private static final Set<String> ROLES = Set.of("ANALYST", "ADMIN");
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_BLOCKED = "BLOCKED";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserManagementService(UserRepository userRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<UserData> findAll() {
        return userRepository.findAllByOrderByLoginAsc();
    }

    @Transactional(readOnly = true)
    public UserData findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: " + id));
    }

    @Transactional
    public UserData create(String login, String password, String role, String email,
                           String firstName, String lastName, String patronymic,
                           Long actorId, String actorLogin) {
        if (login == null || login.isBlank()) {
            throw new InvalidParametersException("Логин обязателен");
        }
        if (userRepository.existsByLogin(login)) {
            throw new ConflictException("Логин уже занят: " + login);
        }
        PasswordPolicy.validate(password);
        String normalizedRole = normalizeRole(role);
        if (email == null || email.isBlank()) {
            throw new InvalidParametersException("Email обязателен");
        }

        UserData user = new UserData();
        user.setLogin(login);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(normalizedRole);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPatronymic(patronymic);
        user.setRegistrationDate(LocalDateTime.now());
        user.setStatus(STATUS_ACTIVE);
        UserData saved = userRepository.save(user);

        auditService.log(actorId, actorLogin, "USER_CREATE", "User", saved.getId(),
                "Создан пользователь " + saved.getLogin() + " с ролью " + normalizedRole);
        return saved;
    }

    @Transactional
    public UserData update(Long id, String email, String firstName, String lastName, String patronymic,
                           Long actorId, String actorLogin) {
        UserData user = findById(id);
        if (email != null) {
            if (email.isBlank()) {
                throw new InvalidParametersException("Email не может быть пустым");
            }
            user.setEmail(email);
        }
        if (firstName != null) {
            user.setFirstName(firstName);
        }
        if (lastName != null) {
            user.setLastName(lastName);
        }
        if (patronymic != null) {
            user.setPatronymic(patronymic);
        }
        UserData saved = userRepository.save(user);
        auditService.log(actorId, actorLogin, "USER_UPDATE", "User", saved.getId(),
                "Обновлены данные пользователя " + saved.getLogin());
        return saved;
    }

    @Transactional
    public UserData changeRole(Long id, String role, Long actorId, String actorLogin) {
        UserData user = findById(id);
        String normalizedRole = normalizeRole(role);

        if (actorId != null && actorId.equals(id)
                && "ADMIN".equals(user.getRole()) && !"ADMIN".equals(normalizedRole)) {
            throw new BusinessRuleException("Администратор не может понизить собственную роль");
        }
        if ("ADMIN".equals(user.getRole()) && !"ADMIN".equals(normalizedRole)) {
            ensureNotLastAdmin(user, "Нельзя понизить роль последнего администратора");
        }

        String previous = user.getRole();
        user.setRole(normalizedRole);
        UserData saved = userRepository.save(user);
        auditService.log(actorId, actorLogin, "USER_ROLE_CHANGE", "User", saved.getId(),
                "Роль пользователя " + saved.getLogin() + " изменена с " + previous + " на " + normalizedRole);
        return saved;
    }

    @Transactional
    public void resetPassword(Long id, String newPassword, Long actorId, String actorLogin) {
        PasswordPolicy.validate(newPassword);
        UserData user = findById(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        auditService.log(actorId, actorLogin, "USER_PASSWORD_RESET", "User", id,
                "Сброшен пароль пользователя " + user.getLogin());
    }

    @Transactional
    public UserData block(Long id, Long actorId, String actorLogin) {
        UserData user = findById(id);
        if (STATUS_BLOCKED.equals(user.getStatus())) {
            return user;
        }
        ensureNotLastAdmin(user, "Нельзя заблокировать последнего администратора");
        user.setStatus(STATUS_BLOCKED);
        UserData saved = userRepository.save(user);
        auditService.log(actorId, actorLogin, "USER_BLOCK", "User", saved.getId(),
                "Заблокирован пользователь " + saved.getLogin());
        return saved;
    }

    @Transactional
    public UserData unblock(Long id, Long actorId, String actorLogin) {
        UserData user = findById(id);
        user.setStatus(STATUS_ACTIVE);
        UserData saved = userRepository.save(user);
        auditService.log(actorId, actorLogin, "USER_UNBLOCK", "User", saved.getId(),
                "Разблокирован пользователь " + saved.getLogin());
        return saved;
    }

    @Transactional
    public void delete(Long id, Long actorId, String actorLogin) {
        UserData user = findById(id);
        ensureNotLastAdmin(user, "Нельзя удалить последнего администратора");
        userRepository.delete(user);
        try {
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessRuleException(
                    "Нельзя удалить пользователя: с ним связаны построенные прогнозы");
        }
        auditService.log(actorId, actorLogin, "USER_DELETE", "User", id,
                "Удалён пользователь " + user.getLogin());
    }

    private String normalizeRole(String role) {
        if (role == null || !ROLES.contains(role)) {
            throw new InvalidParametersException("Некорректная роль: " + role);
        }
        return role;
    }

    private void ensureNotLastAdmin(UserData user, String message) {
        if ("ADMIN".equals(user.getRole()) && STATUS_ACTIVE.equals(user.getStatus())) {
            long activeAdmins = userRepository.countByRoleAndStatus("ADMIN", STATUS_ACTIVE);
            if (activeAdmins <= 1) {
                throw new BusinessRuleException(message);
            }
        }
    }
}
