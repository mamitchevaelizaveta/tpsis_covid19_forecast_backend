package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.dto.RawARIMAOutput;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.integration.JriConnector;
import by.rnpcmt.forecasting.integration.RawROutput;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ArimaForecastStrategy implements ForecastStrategy {

    private final FactDataRepository factDataRepository;
    private final JriConnector jriConnector;

    public ArimaForecastStrategy(FactDataRepository factDataRepository, JriConnector jriConnector) {
        this.factDataRepository = factDataRepository;
        this.jriConnector = jriConnector;
    }

    @Override
    public ModelType getModelType() { return ModelType.ARIMA; }

    @Override
    public void validate(ForecastRequestDto request) {
        Map<String, Double> p = request.getParameters();
        if (p != null) {
            if (p.getOrDefault("p", 0.0) < 0
                    || p.getOrDefault("d", 0.0) < 0
                    || p.getOrDefault("q", 0.0) < 0) {
                throw new InvalidParametersException("Некорректные порядки p, d, q");
            }
        }
    }

    @Override
    public ForecastResultDto forecast(ForecastRequestDto request) {
        List<FactData> history = factDataRepository.findByRegionAndDateRange(
                request.getRegionId(), request.getStartDate(), request.getEndDate());

        List<Integer> ts = history.stream()
                .map(FactData::getNewCases)
                .collect(Collectors.toList());

        Map<String, Double> p = request.getParameters();
        int pOrd = p.getOrDefault("p", 1.0).intValue();
        int dOrd = p.getOrDefault("d", 1.0).intValue();
        int qOrd = p.getOrDefault("q", 1.0).intValue();

        RawARIMAOutput raw = jriConnector.callARIMA(ts, pOrd, dOrd, qOrd, request.getHorizon());

        ForecastResultDto result = new ForecastResultDto();
        result.setModelType(ModelType.ARIMA.name());
        result.setPredictedValues(raw.predicted());
        return result;
    }
}