package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.NotificationData;
import by.rnpcmt.forecasting.data.repository.NotificationRepository;
import jakarta.transaction.Transactional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;

    public NotificationService(NotificationRepository notificationRepository, JavaMailSender mailSender) {
        this.notificationRepository = notificationRepository;
        this.mailSender = mailSender;
    }

    public void sendNotification(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    public void sendNewDataAlert(String email, String sourceName) {
        sendNotification(email, "Поступление новых данных",
                "Обнаружены новые данные в источнике: " + sourceName);
    }

    @Transactional
    public List<NotificationData> getAllNotifications() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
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
    }

    // Удобные методы для вызова из других сервисов
    @Transactional
    public void notifyDataLoaded(String sourceInfo) {
        createNotification("Данные загружены", "Успешно обработан источник: " + sourceInfo, NotificationData.NotificationType.DATA_LOADED);
    }

    @Transactional
    public void notifyForecastCompleted(String modelType, String regionName) {
        createNotification("Прогноз построен", String.format("Успешно завершен прогноз методом %s для региона %s", modelType, regionName), NotificationData.NotificationType.FORECAST_COMPLETED);
    }

}