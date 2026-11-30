package by.rnpcmt.forecasting.data.repository;

import by.rnpcmt.forecasting.data.entity.ModelParametersData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ModelParametersRepository extends JpaRepository<ModelParametersData, Long> {
    // Получение параметров для конкретной модели прогнозирования
    Optional<ModelParametersData> findByModelId(Long modelId);
}