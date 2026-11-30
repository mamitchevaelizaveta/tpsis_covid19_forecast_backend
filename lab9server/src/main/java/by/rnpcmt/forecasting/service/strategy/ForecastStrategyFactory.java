package by.rnpcmt.forecasting.service.strategy;

import by.rnpcmt.forecasting.data.entity.ModelType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ForecastStrategyFactory {

    private final Map<ModelType, ForecastStrategy> strategies;

    public ForecastStrategyFactory(List<ForecastStrategy> strategyList) {
        this.strategies = strategyList.stream()
                .collect(Collectors.toMap(ForecastStrategy::getModelType, Function.identity()));
    }

    public ForecastStrategy getStrategy(ModelType modelType) {
        ForecastStrategy strategy = strategies.get(modelType);
        if (strategy == null) {
            throw new IllegalArgumentException("Неподдерживаемый метод прогнозирования: " + modelType);
        }
        return strategy;
    }
}