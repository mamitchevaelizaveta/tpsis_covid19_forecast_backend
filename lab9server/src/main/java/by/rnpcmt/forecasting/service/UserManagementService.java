package by.rnpcmt.forecasting.service;

import org.springframework.stereotype.Service;

//import by.rnpcmt.forecasting.data.entity.UserData;
//import by.rnpcmt.forecasting.data.repository.UserRepository;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.transaction.annotation.Transactional;
//import java.time.LocalDateTime;

@Service
public class UserManagementService {

//    private final UserRepository userRepository;
//    private final PasswordEncoder passwordEncoder;
//
//    public UserManagementService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
//        this.userRepository = userRepository;
//        this.passwordEncoder = passwordEncoder;
//    }
//
//    @Transactional
//    public UserData createUser(String login, String password, String role, String email) {
//        if (userRepository.existsByLogin(login)) {
//            throw new RuntimeException("Логин уже занят");
//        }
//
//        UserData user = UserData.builder()
//                .login(login)
//                .passwordHash(passwordEncoder.encode(password))
//                .role(role)
//                .email(email)
//                .registrationDate(LocalDateTime.now())
//                .status("ACTIVE")
//                .build();
//
//        return userRepository.save(user);
//    }
//
//    @Transactional
//    public void blockUser(Long userId) {
//        UserData user = userRepository.findById(userId)
//                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
//        user.setStatus("BLOCKED");
//        userRepository.save(user);
//    }

}