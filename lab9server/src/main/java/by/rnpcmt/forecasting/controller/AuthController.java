package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.AuthApi;
import by.rnpcmt.forecasting.controller.model.AuthRequestDto;
import by.rnpcmt.forecasting.controller.model.AuthResponseDto;
import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController implements AuthApi {

    private final UserRepository userRepository;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public ResponseEntity<AuthResponseDto> authLoginPost(AuthRequestDto request) {
        UserData user = userRepository.findByLogin(request.getLogin())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // TODO: заменить на PasswordEncoder.matches(...) после подключения Spring Security
        if (!request.getPassword().equals(user.getPasswordHash())) {
            return ResponseEntity.status(401).build();
        }

        AuthResponseDto resp = new AuthResponseDto();
        resp.setToken("dummy-jwt-token");
        resp.setFullName(
                (user.getLastName() != null ? user.getLastName() + " " : "")
                        + (user.getFirstName() != null ? user.getFirstName() : "")
        );
        resp.setRole(AuthResponseDto.RoleEnum.valueOf(user.getRole()));
        return ResponseEntity.ok(resp);
    }
}