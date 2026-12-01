package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.NotificationSettingsData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationSettingsRepository extends JpaRepository<NotificationSettingsData, Long> {
    Optional<NotificationSettingsData> findByUserId(Long userId);

    List<NotificationSettingsData> findByEmailEnabledTrue();
}
