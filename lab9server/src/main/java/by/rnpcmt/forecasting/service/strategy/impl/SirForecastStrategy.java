package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.dto.RawSIR;
import by.rnpcmt.forecasting.exception.InsufficientDataException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.integration.JriConnector;
import by.rnpcmt.forecasting.integration.RawROutput;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SirForecastStrategy implements ForecastStrategy {

    private final FactDataRepository factDataRepository;
    private final JriConnector jriConnector;
    private static final int MIN_RECORDS_FOR_SIR = 30;

    public SirForecastStrategy(FactDataRepository factDataRepository, JriConnector jriConnector) {
        this.factDataRepository = factDataRepository;
        this.jriConnector = jriConnector;
    }

    @Override
    public ModelType getModelType() { return ModelType.SIR; }

    @Override
    public void validate(ForecastRequestDto request) {
        Map<String, Double> params = request.getParameters();
        Double beta  = params != null ? params.get("beta")  : null;
        Double gamma = params != null ? params.get("gamma") : null;
        Double s0    = params != null ? params.get("initialSusceptible") : null;

        if (beta == null || gamma == null || s0 == null
                || beta <= 0 || gamma <= 0 || s0 <= 0
                || request.getHorizon() == null || request.getHorizon() <= 0) {
            throw new InvalidParametersException("Некорректные параметры модели SIR");
        }
    }

    @Override
    public ForecastResultDto forecast(ForecastRequestDto request) {
        List<FactData> history = factDataRepository.findByRegionAndDateRange(
                request.getRegionId(), request.getStartDate(), request.getEndDate());

        if (history.size() < MIN_RECORDS_FOR_SIR) {
            throw new InsufficientDataException("Недостаточно данных для SIR-модели: требуется минимум "
                    + MIN_RECORDS_FOR_SIR + ", получено " + history.size());
        }

        Map<String, Double> params = request.getParameters();
        double beta  = params.get("beta");
        double gamma = params.get("gamma");
        double s0    = params.get("initialSusceptible");

        List<Integer> timeSeries = history.stream()
                .map(FactData::getNewCases)
                .collect(Collectors.toList());

        RawSIR raw = jriConnector.getSIR(timeSeries, beta, gamma, s0, request.getHorizon());

        ForecastResultDto result = new ForecastResultDto();
        result.setModelType(ModelType.SIR.name());
        result.setPredictedValues(raw.predicted());   // List<Double> — совпадает
        result.setR0(beta / gamma);                       // Double — совпадает
        return result;
    }
}