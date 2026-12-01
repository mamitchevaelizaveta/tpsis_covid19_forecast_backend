package by.rnpcmt.forecasting.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notifications.scheduler-enabled", havingValue = "true")
public class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);

    private final NotificationService notificationService;

    public NotificationScheduler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelayString = "${app.notifications.check-interval-ms:3600000}",
            initialDelayString = "${app.notifications.check-interval-ms:3600000}")
    public void checkNotifications() {
        try {
            notificationService.checkForNewData();
            notificationService.checkForStaleData();
        } catch (Exception e) {
            log.warn("Ошибка фоновой проверки уведомлений: {}", e.getMessage());
        }
    }
}
