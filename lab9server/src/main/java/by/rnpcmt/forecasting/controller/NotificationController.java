package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.NotificationsApi;
import by.rnpcmt.forecasting.controller.model.NotificationDto;
import by.rnpcmt.forecasting.data.entity.NotificationData;
import by.rnpcmt.forecasting.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
public class NotificationController implements NotificationsApi {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public ResponseEntity<List<NotificationDto>> notificationsGet() {
        List<NotificationDto> dtos = notificationService.getAllNotifications().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    private NotificationDto mapToDto(NotificationData entity) {
        NotificationDto dto = new NotificationDto();
        dto.setId(entity.getId());
        dto.setTitle(entity.getTitle());
        dto.setMessage(entity.getMessage());
        dto.setType(NotificationDto.TypeEnum.fromValue(entity.getType().name()));
        dto.setIsRead(entity.isRead());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}