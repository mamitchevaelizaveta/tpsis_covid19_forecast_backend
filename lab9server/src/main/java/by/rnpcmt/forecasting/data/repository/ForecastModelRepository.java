package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ForecastModelData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ForecastModelRepository extends JpaRepository<ForecastModelData, Long> {
    Optional<ForecastModelData> findByModelType(ModelType modelType);
    List<ForecastModelData> findByHorizon(Integer horizon);
}