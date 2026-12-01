package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.NotificationData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationData, Long> {

    List<NotificationData> findAllByOrderByCreatedAtDesc();

    List<NotificationData> findByTypeOrderByCreatedAtDesc(NotificationData.NotificationType type);

    List<NotificationData> findByIsReadOrderByCreatedAtDesc(boolean isRead);

    List<NotificationData> findByTypeAndIsReadOrderByCreatedAtDesc(
            NotificationData.NotificationType type, boolean isRead);

    Optional<NotificationData> findFirstByTypeOrderByCreatedAtDesc(NotificationData.NotificationType type);
}
