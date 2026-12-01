package by.rnpcmt.forecasting.config;

import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(name = "app.init.default-users", havingValue = "true", matchIfMissing = true)
public class DefaultUsersInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultUsersInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DefaultUsersInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        createUser("admin", "Admin123!", "ADMIN", "admin@rnpcmt.by", "Администратор");
        createUser("analyst", "Analyst123!", "ANALYST", "analyst@rnpcmt.by", "Аналитик");
        log.info("Созданы пользователи по умолчанию: admin / Admin123! и analyst / Analyst123!");
    }

    private void createUser(String login, String password, String role, String email, String firstName) {
        UserData user = new UserData();
        user.setLogin(login);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setRegistrationDate(LocalDateTime.now());
        user.setStatus("ACTIVE");
        userRepository.save(user);
    }
}
