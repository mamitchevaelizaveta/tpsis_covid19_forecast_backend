package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ForecastRunData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ForecastRunRepository extends JpaRepository<ForecastRunData, Long> {

    List<ForecastRunData> findAllByOrderByCreatedAtDesc();

    List<ForecastRunData> findByRegionIdOrderByCreatedAtDesc(Long regionId);

    List<ForecastRunData> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ForecastRunData> findByRegionIdAndUserIdOrderByCreatedAtDesc(Long regionId, Long userId);

    Optional<ForecastRunData> findFirstByRegionIdOrderByCreatedAtDesc(Long regionId);
}
