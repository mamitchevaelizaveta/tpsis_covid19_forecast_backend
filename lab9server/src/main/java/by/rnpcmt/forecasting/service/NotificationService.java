package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.controller.model.NotificationSettingsDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import by.rnpcmt.forecasting.data.entity.NotificationData;
import by.rnpcmt.forecasting.data.entity.NotificationSettingsData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.ImportMetadataRepository;
import by.rnpcmt.forecasting.data.repository.NotificationRepository;
import by.rnpcmt.forecasting.data.repository.NotificationSettingsRepository;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final NotificationSettingsRepository settingsRepository;
    private final ImportMetadataRepository importMetadataRepository;
    private final FactDataRepository factDataRepository;
    private final JavaMailSender mailSender;
    private final boolean emailEnabled;
    private final int defaultStaleThresholdDays;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationSettingsRepository settingsRepository,
                               ImportMetadataRepository importMetadataRepository,
                               FactDataRepository factDataRepository,
                               JavaMailSender mailSender,
                               @Value("${app.notifications.email-enabled:false}") boolean emailEnabled,
                               @Value("${app.notifications.stale-threshold-days:7}") int defaultStaleThresholdDays) {
        this.notificationRepository = notificationRepository;
        this.settingsRepository = settingsRepository;
        this.importMetadataRepository = importMetadataRepository;
        this.factDataRepository = factDataRepository;
        this.mailSender = mailSender;
        this.emailEnabled = emailEnabled;
        this.defaultStaleThresholdDays = defaultStaleThresholdDays;
    }

    @Transactional
    public void sendNotification(String to, String subject, String text) {
        if (to == null || to.isBlank()) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to.split("[,;]"));
            message.setSubject(subject);
            message.setText(text);
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Не удалось отправить email: {}", e.getMessage());
        }
    }

    public void sendNewDataAlert(String email, String sourceName) {
        sendNotification(email, "Поступление новых данных",
                "Обнаружены новые данные в источнике: " + sourceName);
    }

    @Transactional(readOnly = true)
    public List<NotificationData> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<NotificationData> getNotifications(String type, Boolean isRead) {
        NotificationData.NotificationType parsedType = parseType(type);
        if (parsedType != null && isRead != null) {
            return notificationRepository.findByTypeAndIsReadOrderByCreatedAtDesc(parsedType, isRead);
        }
        if (parsedType != null) {
            return notificationRepository.findByTypeOrderByCreatedAtDesc(parsedType);
        }
        if (isRead != null) {
            return notificationRepository.findByIsReadOrderByCreatedAtDesc(isRead);
        }
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void markAsRead(Long id) {
        NotificationData notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Уведомление не найдено: " + id));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void createNotification(String title, String message, NotificationData.NotificationType type) {
        NotificationData notification = new NotificationData();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setRead(false);
        notificationRepository.save(notification);

        sendEmailToSubscribers(type, title, message);
    }

    @Transactional
    public void notifyDataLoaded(String sourceInfo) {
        createNotification("Данные загружены",
                "Успешно обработан источник: " + sourceInfo,
                NotificationData.NotificationType.DATA_LOADED);
    }

    @Transactional
    public void notifyForecastCompleted(String modelType, String regionName) {
        createNotification("Прогноз построен",
                String.format("Успешно завершён прогноз методом %s для региона %s", modelType, regionName),
                NotificationData.NotificationType.FORECAST_COMPLETED);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyForecastError(String modelType, String regionName, String reason) {
        createNotification("Ошибка прогнозирования",
                String.format("Не удалось построить прогноз методом %s для региона %s: %s",
                        modelType, regionName, reason),
                NotificationData.NotificationType.SYSTEM);
    }

    @Transactional(readOnly = true)
    public NotificationSettingsData getSettings(Long userId) {
        return settingsRepository.findByUserId(userId).orElseGet(() -> defaultSettings(userId));
    }

    @Transactional
    public NotificationSettingsData updateSettings(Long userId, NotificationSettingsDto dto) {
        NotificationSettingsData settings = settingsRepository.findByUserId(userId)
                .orElseGet(() -> defaultSettings(userId));

        if (dto.getDataLoadedEnabled() != null) {
            settings.setDataLoadedEnabled(dto.getDataLoadedEnabled());
        }
        if (dto.getDataStaleEnabled() != null) {
            settings.setDataStaleEnabled(dto.getDataStaleEnabled());
        }
        if (dto.getForecastCompletedEnabled() != null) {
            settings.setForecastCompletedEnabled(dto.getForecastCompletedEnabled());
        }
        if (dto.getForecastErrorEnabled() != null) {
            settings.setForecastErrorEnabled(dto.getForecastErrorEnabled());
        }
        if (dto.getInAppEnabled() != null) {
            settings.setInAppEnabled(dto.getInAppEnabled());
        }
        if (dto.getEmailEnabled() != null) {
            settings.setEmailEnabled(dto.getEmailEnabled());
        }
        if (dto.getRecipients() != null) {
            settings.setRecipients(dto.getRecipients());
        }
        if (dto.getStaleThresholdDays() != null) {
            if (dto.getStaleThresholdDays() <= 0) {
                throw new InvalidParametersException("Порог устаревания должен быть положительным");
            }
            settings.setStaleThresholdDays(dto.getStaleThresholdDays());
        }
        if (dto.getCheckPeriodMinutes() != null) {
            if (dto.getCheckPeriodMinutes() <= 0) {
                throw new InvalidParametersException("Период проверки должен быть положительным");
            }
            settings.setCheckPeriodMinutes(dto.getCheckPeriodMinutes());
        }
        settings.setUpdatedAt(LocalDateTime.now());
        return settingsRepository.save(settings);
    }

    @Transactional
    public void checkForNewData() {
        ImportMetadataData latestImport = importMetadataRepository
                .findFirstByOrderByImportedAtDesc().orElse(null);
        if (latestImport == null) {
            return;
        }
        NotificationData lastNotification = notificationRepository
                .findFirstByTypeOrderByCreatedAtDesc(NotificationData.NotificationType.DATA_LOADED)
                .orElse(null);
        if (lastNotification == null
                || latestImport.getImportedAt().isAfter(lastNotification.getCreatedAt())) {
            notifyDataLoaded(latestImport.getSourceType());
        }
    }

    @Transactional
    public void checkForStaleData() {
        FactData latestFact = factDataRepository.findFirstByOrderByDateDesc().orElse(null);
        if (latestFact == null) {
            return;
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(
                latestFact.getDate(), LocalDate.now());
        if (days <= defaultStaleThresholdDays) {
            return;
        }

        LocalDateTime since = LocalDateTime.now().minusHours(24);
        boolean alreadyNotified = notificationRepository
                .findAllByOrderByCreatedAtDesc().stream()
                .anyMatch(n -> n.getType() == NotificationData.NotificationType.SYSTEM
                        && n.getCreatedAt().isAfter(since)
                        && n.getTitle().contains("устарел"));
        if (!alreadyNotified) {
            createNotification("Данные устарели",
                    String.format("Последние данные датированы %s (%d дн. назад). Требуется загрузка.",
                            latestFact.getDate(), days),
                    NotificationData.NotificationType.SYSTEM);
        }
    }

    private NotificationSettingsData defaultSettings(Long userId) {
        NotificationSettingsData settings = new NotificationSettingsData();
        settings.setUserId(userId);
        settings.setStaleThresholdDays(defaultStaleThresholdDays);
        settings.setUpdatedAt(LocalDateTime.now());
        return settings;
    }

    private void sendEmailToSubscribers(NotificationData.NotificationType type, String title, String text) {
        if (!emailEnabled) {
            return;
        }
        List<NotificationSettingsData> subscribers = settingsRepository.findByEmailEnabledTrue();
        for (NotificationSettingsData settings : subscribers) {
            if (isTypeEnabled(settings, type) && settings.getRecipients() != null) {
                sendNotification(settings.getRecipients(), title, text);
            }
        }
    }

    private boolean isTypeEnabled(NotificationSettingsData settings, NotificationData.NotificationType type) {
        return switch (type) {
            case DATA_LOADED -> settings.isDataLoadedEnabled();
            case FORECAST_COMPLETED -> settings.isForecastCompletedEnabled();
            case SYSTEM -> settings.isForecastErrorEnabled() || settings.isDataStaleEnabled();
        };
    }

    private NotificationData.NotificationType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return NotificationData.NotificationType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidParametersException("Некорректный тип уведомления: " + type);
        }
    }
}
