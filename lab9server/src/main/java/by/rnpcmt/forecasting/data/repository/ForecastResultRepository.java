package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ForecastResultData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ForecastResultRepository extends JpaRepository<ForecastResultData, Long> {

    List<ForecastResultData> findByRunIdOrderByForecastDateAsc(Long runId);

    Optional<ForecastResultData> findFirstByRunIdOrderByForecastDateAsc(Long runId);
}
