package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.dto.RawSlidingTrend;
import by.rnpcmt.forecasting.exception.InsufficientDataException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.integration.JriConnector;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import by.rnpcmt.forecasting.service.strategy.ForecastSupport;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SlidingTrendForecastStrategy implements ForecastStrategy {

    private static final int MIN_RECORDS = 3;
    private static final double Z = 1.96;

    private final FactDataRepository factDataRepository;
    private final JriConnector jriConnector;

    public SlidingTrendForecastStrategy(FactDataRepository factDataRepository,
                                        JriConnector jriConnector) {
        this.factDataRepository = factDataRepository;
        this.jriConnector = jriConnector;
    }

    @Override
    public ModelType getModelType() {
        return ModelType.SLIDING_TREND;
    }

    @Override
    public void validate(ForecastRequestDto request) {
        ForecastSupport.validateHorizon(request.getHorizon());
        Map<String, Double> params = request.getParameters();
        double window = ForecastSupport.param(params, "window", 7);
        if (window < 2) {
            throw new InvalidParametersException("Длина окна должна быть не меньше 2");
        }
        double confidence = ForecastSupport.param(params, "confidence", 0.95);
        if (confidence <= 0 || confidence >= 1) {
            throw new InvalidParametersException("Доверительная вероятность должна быть в диапазоне (0; 1)");
        }
    }

    @Override
    public ForecastResultDto forecast(ForecastRequestDto request) {
        List<FactData> history = ForecastSupport.loadHistory(factDataRepository, request);
        if (history.size() < MIN_RECORDS) {
            throw new InsufficientDataException("Недостаточно данных для скользящего тренда: требуется минимум "
                    + MIN_RECORDS + ", получено " + history.size());
        }

        Map<String, Double> params = request.getParameters();
        int window = (int) ForecastSupport.param(params, "window", 7);
        double confidence = ForecastSupport.param(params, "confidence", 0.95);
        if (window > history.size()) {
            window = history.size();
        }

        List<Integer> series = ForecastSupport.series(history);
        RawSlidingTrend raw = jriConnector.getSlidingTrend(
                series, window, request.getHorizon(), confidence);

        ForecastResultDto result = new ForecastResultDto();
        result.setModelType(ModelType.SLIDING_TREND.name());
        result.setPredictedValues(raw.predicted());
        result.setActualSeries(ForecastSupport.asDoubles(series));
        result.setRmse(raw.rmse());
        result.setMape(raw.mape());
        result.setMae(raw.mae());
        result.setAic(raw.aic());
        result.setLowerBoundSeries(ForecastSupport.lowerBounds(raw.predicted(), raw.rmse(), Z));
        result.setUpperBoundSeries(ForecastSupport.upperBounds(raw.predicted(), raw.rmse(), Z));
        return result;
    }
}
