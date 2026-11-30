package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.UsersApi;
import by.rnpcmt.forecasting.controller.model.UserDto;
import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class UsersController implements UsersApi {

    private final UserRepository userRepository;

    public UsersController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public ResponseEntity<List<UserDto>> usersGet() {
        List<UserDto> dtos = userRepository.findAll().stream()
                .map(this::toDto)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    private UserDto toDto(UserData u) {
        UserDto dto = new UserDto();
        dto.setId(u.getId());
        dto.setLogin(u.getLogin());
        dto.setEmail(u.getEmail());
        dto.setRole(UserDto.RoleEnum.valueOf(u.getRole()));
        dto.setStatus(UserDto.StatusEnum.valueOf(u.getStatus()));
        return dto;
    }
}