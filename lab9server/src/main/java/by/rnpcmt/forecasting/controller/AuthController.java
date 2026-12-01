package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.AuthApi;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
public class AuthController implements AuthApi {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserManagementService userManagementService;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtService jwtService,
                          UserRepository userRepository,
                          UserManagementService userManagementService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.userManagementService = userManagementService;
    }

    @Override
    public ResponseEntity<AuthResponseDto> authLoginPost(AuthRequestDto request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getLogin(), request.getPassword()));
        } catch (DisabledException | LockedException e) {
            throw new ForbiddenException(
                    "Учётная запись заблокирована. Обратитесь к администратору.");
        } catch (Exception e) {
            throw new UnauthorizedException("Неверный логин или пароль");
        }

        AuthenticatedUser principal = (AuthenticatedUser) authentication.getPrincipal();
        UserData user = userRepository.findByLogin(principal.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Пользователь не найден"));

        user.setLastLoginDate(LocalDateTime.now());
        userRepository.save(user);

        AuthResponseDto response = new AuthResponseDto();
        response.setToken(jwtService.generateToken(principal));
        response.setFullName(buildFullName(user));
        response.setRole(AuthResponseDto.RoleEnum.fromValue(principal.getRole()));
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<UserDto> authRegisterPost(RegisterRequestDto request) {
        UserData user = userManagementService.create(
                request.getLogin(),
                request.getPassword(),
                "ANALYST",
                request.getEmail(),
                request.getFirstName(),
                request.getLastName(),
                request.getPatronymic(),
                null,
                "self-registration");
        return ResponseEntity.ok(DtoMapper.toUserDto(user));
    }

    private String buildFullName(UserData user) {
        StringBuilder sb = new StringBuilder();
        if (user.getLastName() != null) {
            sb.append(user.getLastName());
        }
        if (user.getFirstName() != null) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(user.getFirstName());
        }
        return sb.length() > 0 ? sb.toString() : user.getLogin();
    }
}
