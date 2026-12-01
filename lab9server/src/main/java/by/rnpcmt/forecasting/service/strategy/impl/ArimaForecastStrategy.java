package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.dto.RawARIMAOutput;
import by.rnpcmt.forecasting.exception.InsufficientDataException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.integration.JriConnector;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import by.rnpcmt.forecasting.service.strategy.ForecastSupport;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ArimaForecastStrategy implements ForecastStrategy {

    private static final int MIN_RECORDS = 20;
    private static final double Z = 1.96;

    private final FactDataRepository factDataRepository;
    private final JriConnector jriConnector;

    public ArimaForecastStrategy(FactDataRepository factDataRepository, JriConnector jriConnector) {
        this.factDataRepository = factDataRepository;
        this.jriConnector = jriConnector;
    }

    @Override
    public ModelType getModelType() {
        return ModelType.ARIMA;
    }

    @Override
    public void validate(ForecastRequestDto request) {
        ForecastSupport.validateHorizon(request.getHorizon());
        Map<String, Double> params = request.getParameters();
        if (params != null) {
            for (String key : List.of("p", "d", "q", "P", "D", "Q")) {
                Double value = params.get(key);
                if (value != null && value < 0) {
                    throw new InvalidParametersException("Некорректный порядок модели: " + key);
                }
            }
        }
    }

    @Override
    public ForecastResultDto forecast(ForecastRequestDto request) {
        List<FactData> history = ForecastSupport.loadHistory(factDataRepository, request);
        if (history.size() < MIN_RECORDS) {
            throw new InsufficientDataException("Недостаточно данных для ARIMA: требуется минимум "
                    + MIN_RECORDS + ", получено " + history.size());
        }

        List<Integer> series = ForecastSupport.series(history);
        Map<String, Double> params = request.getParameters();

        int p = (int) ForecastSupport.param(params, "p", 1);
        int d = (int) ForecastSupport.param(params, "d", 1);
        int q = (int) ForecastSupport.param(params, "q", 1);
        int seasonalP = (int) ForecastSupport.param(params, "P", 0);
        int seasonalD = (int) ForecastSupport.param(params, "D", 0);
        int seasonalQ = (int) ForecastSupport.param(params, "Q", 0);

        RawARIMAOutput raw = jriConnector.callARIMA(series, p, d, q,
                seasonalP, seasonalD, seasonalQ, request.getHorizon());

        ForecastResultDto result = new ForecastResultDto();
        result.setModelType(ModelType.ARIMA.name());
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
