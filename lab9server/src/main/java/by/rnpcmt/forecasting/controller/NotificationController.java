package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.NotificationsApi;
import by.rnpcmt.forecasting.controller.model.NotificationDto;
import by.rnpcmt.forecasting.controller.model.NotificationSettingsDto;
import by.rnpcmt.forecasting.data.entity.NotificationSettingsData;
import by.rnpcmt.forecasting.security.SecurityUtils;
import by.rnpcmt.forecasting.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NotificationController implements NotificationsApi {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public ResponseEntity<List<NotificationDto>> notificationsGet(String type, Boolean isRead) {
        List<NotificationDto> dtos = notificationService.getNotifications(type, isRead).stream()
                .map(DtoMapper::toNotificationDto)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    @Override
    public ResponseEntity<Void> notificationsIdReadPost(Long id) {
        notificationService.markAsRead(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<NotificationSettingsDto> notificationsSettingsGet() {
        NotificationSettingsData settings =
                notificationService.getSettings(SecurityUtils.currentUserId());
        return ResponseEntity.ok(toSettingsDto(settings));
    }

    @Override
    public ResponseEntity<NotificationSettingsDto> notificationsSettingsPut(NotificationSettingsDto dto) {
        NotificationSettingsData saved = notificationService.updateSettings(
                SecurityUtils.currentUserId(), dto);
        return ResponseEntity.ok(toSettingsDto(saved));
    }

    private NotificationSettingsDto toSettingsDto(NotificationSettingsData settings) {
        NotificationSettingsDto dto = new NotificationSettingsDto();
        dto.setDataLoadedEnabled(settings.isDataLoadedEnabled());
        dto.setDataStaleEnabled(settings.isDataStaleEnabled());
        dto.setForecastCompletedEnabled(settings.isForecastCompletedEnabled());
        dto.setForecastErrorEnabled(settings.isForecastErrorEnabled());
        dto.setInAppEnabled(settings.isInAppEnabled());
        dto.setEmailEnabled(settings.isEmailEnabled());
        dto.setRecipients(settings.getRecipients());
        dto.setStaleThresholdDays(settings.getStaleThresholdDays());
        dto.setCheckPeriodMinutes(settings.getCheckPeriodMinutes());
        return dto;
    }
}
