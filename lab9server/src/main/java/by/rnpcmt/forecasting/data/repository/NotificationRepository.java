package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.NotificationData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationData, Long> {
    // Получить все уведомления, отсортированные по дате (сначала новые)
    List<NotificationData> findAllByOrderByCreatedAtDesc();
}