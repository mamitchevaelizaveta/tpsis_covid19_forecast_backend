package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ForecastResultData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ForecastResultRepository extends JpaRepository<ForecastResultData, Long> {

    // История прогнозов для конкретного пользователя
    List<ForecastResultData> findByUserIdOrderByForecastDateDesc(Long userId);

    // Прогнозы по региону за определенный период
    List<ForecastResultData> findByRegionIdAndForecastDateBetween(
            Long regionId, LocalDate startDate, LocalDate endDate);
}