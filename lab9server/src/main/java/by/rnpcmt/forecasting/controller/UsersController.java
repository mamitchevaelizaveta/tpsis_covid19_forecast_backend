package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.UsersApi;
import by.rnpcmt.forecasting.controller.model.AuditLogDto;
import by.rnpcmt.forecasting.controller.model.PasswordResetRequestDto;
import by.rnpcmt.forecasting.controller.model.RoleUpdateRequestDto;
import by.rnpcmt.forecasting.controller.model.UserCreateRequestDto;
import by.rnpcmt.forecasting.controller.model.UserDto;
import by.rnpcmt.forecasting.controller.model.UserUpdateRequestDto;
import by.rnpcmt.forecasting.security.SecurityUtils;
import by.rnpcmt.forecasting.service.AuditService;
import by.rnpcmt.forecasting.service.UserManagementService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class UsersController implements UsersApi {

    private final UserManagementService userManagementService;
    private final AuditService auditService;

    public UsersController(UserManagementService userManagementService,
                           AuditService auditService) {
        this.userManagementService = userManagementService;
        this.auditService = auditService;
    }

    @Override
    public ResponseEntity<List<UserDto>> usersGet() {
        List<UserDto> users = userManagementService.findAll().stream()
                .map(DtoMapper::toUserDto)
                .toList();
        return ResponseEntity.ok(users);
    }

    @Override
    public ResponseEntity<UserDto> usersCreatePost(UserCreateRequestDto request) {
        Long actorId = SecurityUtils.currentUserId();
        String actorLogin = SecurityUtils.currentLogin();
        return ResponseEntity.ok(DtoMapper.toUserDto(
                userManagementService.create(
                        request.getLogin(),
                        request.getPassword(),
                        request.getRole() != null ? request.getRole().getValue() : null,
                        request.getEmail(),
                        request.getFirstName(),
                        request.getLastName(),
                        request.getPatronymic(),
                        actorId,
                        actorLogin)));
    }

    @Override
    public ResponseEntity<UserDto> usersIdGet(Long id) {
        return ResponseEntity.ok(DtoMapper.toUserDto(userManagementService.findById(id)));
    }

    @Override
    public ResponseEntity<UserDto> usersIdPut(Long id, UserUpdateRequestDto request) {
        Long actorId = SecurityUtils.currentUserId();
        String actorLogin = SecurityUtils.currentLogin();
        return ResponseEntity.ok(DtoMapper.toUserDto(
                userManagementService.update(id,
                        request.getEmail(),
                        request.getFirstName(),
                        request.getLastName(),
                        request.getPatronymic(),
                        actorId,
                        actorLogin)));
    }

    @Override
    public ResponseEntity<Void> usersIdDelete(Long id) {
        userManagementService.delete(id, SecurityUtils.currentUserId(), SecurityUtils.currentLogin());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<UserDto> usersIdRolePost(Long id, RoleUpdateRequestDto request) {
        Long actorId = SecurityUtils.currentUserId();
        String actorLogin = SecurityUtils.currentLogin();
        return ResponseEntity.ok(DtoMapper.toUserDto(
                userManagementService.changeRole(id, request.getRole().getValue(), actorId, actorLogin)));
    }

    @Override
    public ResponseEntity<Void> usersIdPasswordPost(Long id, PasswordResetRequestDto request) {
        userManagementService.resetPassword(id, request.getNewPassword(),
                SecurityUtils.currentUserId(), SecurityUtils.currentLogin());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<UserDto> usersIdBlockPost(Long id) {
        return ResponseEntity.ok(DtoMapper.toUserDto(
                userManagementService.block(id, SecurityUtils.currentUserId(), SecurityUtils.currentLogin())));
    }

    @Override
    public ResponseEntity<UserDto> usersIdUnblockPost(Long id) {
        return ResponseEntity.ok(DtoMapper.toUserDto(
                userManagementService.unblock(id, SecurityUtils.currentUserId(), SecurityUtils.currentLogin())));
    }

    @Override
    public ResponseEntity<List<AuditLogDto>> auditGet(String actorLogin, String action) {
        List<AuditLogDto> entries = auditService.find(actorLogin, action).stream()
                .map(DtoMapper::toAuditLogDto)
                .toList();
        return ResponseEntity.ok(entries);
    }
}
