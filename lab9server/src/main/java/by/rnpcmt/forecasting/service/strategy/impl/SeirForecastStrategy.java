package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import by.rnpcmt.forecasting.dto.RawSEIR;
import by.rnpcmt.forecasting.exception.InsufficientDataException;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.integration.JriConnector;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import by.rnpcmt.forecasting.service.strategy.ForecastSupport;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SeirForecastStrategy implements ForecastStrategy {

    private static final int MIN_RECORDS = 30;

    private final FactDataRepository factDataRepository;
    private final RegionRepository regionRepository;
    private final JriConnector jriConnector;

    public SeirForecastStrategy(FactDataRepository factDataRepository,
                                RegionRepository regionRepository,
                                JriConnector jriConnector) {
        this.factDataRepository = factDataRepository;
        this.regionRepository = regionRepository;
        this.jriConnector = jriConnector;
    }

    @Override
    public ModelType getModelType() {
        return ModelType.SEIR;
    }

    @Override
    public void validate(ForecastRequestDto request) {
        ForecastSupport.validateHorizon(request.getHorizon());
        Map<String, Double> params = request.getParameters();
        double beta = ForecastSupport.param(params, "beta", 0.3);
        double gamma = ForecastSupport.param(params, "gamma", 0.1);
        double alpha = ForecastSupport.param(params, "alpha", 0.2);
        if (beta <= 0 || gamma <= 0 || alpha <= 0) {
            throw new InvalidParametersException(
                    "Параметры beta, gamma и alpha должны быть положительными");
        }
    }

    @Override
    public ForecastResultDto forecast(ForecastRequestDto request) {
        List<FactData> history = ForecastSupport.loadHistory(factDataRepository, request);
        if (history.size() < MIN_RECORDS) {
            throw new InsufficientDataException("Недостаточно данных для SEIR: требуется минимум "
                    + MIN_RECORDS + ", получено " + history.size());
        }

        Map<String, Double> params = request.getParameters();
        double beta = ForecastSupport.param(params, "beta", 0.3);
        double gamma = ForecastSupport.param(params, "gamma", 0.1);
        double alpha = ForecastSupport.param(params, "alpha", 0.2);
        double susceptible = resolveSusceptible(request, params);
        double exposed = ForecastSupport.param(params, "initialExposed", 0);
        double infected = ForecastSupport.param(params, "initialInfected", recentMax(history));

        List<Integer> series = ForecastSupport.series(history);
        RawSEIR raw = jriConnector.getSEIR(series, beta, gamma, alpha,
                susceptible, exposed, infected, request.getHorizon());

        ForecastResultDto result = new ForecastResultDto();
        result.setModelType(ModelType.SEIR.name());
        result.setPredictedValues(raw.predicted());
        result.setSusceptibleSeries(raw.susceptible());
        result.setExposedSeries(raw.exposed());
        result.setInfectedSeries(raw.infected());
        result.setRecoveredSeries(raw.recovered());
        result.setActualSeries(ForecastSupport.asDoubles(series));
        result.setR0(raw.r0());
        result.setRt(raw.rt());
        return result;
    }

    private double resolveSusceptible(ForecastRequestDto request, Map<String, Double> params) {
        Double explicit = params != null ? params.get("initialSusceptible") : null;
        if (explicit != null && explicit > 0) {
            return explicit;
        }
        RegionData region = regionRepository.findById(request.getRegionId())
                .orElseThrow(() -> new InvalidParametersException(
                        "Регион не найден: " + request.getRegionId()));
        return region.getPopulation() != null ? region.getPopulation().doubleValue() : 9_400_000d;
    }

    private double recentMax(List<FactData> history) {
        int from = Math.max(0, history.size() - 7);
        double max = 0;
        for (int i = from; i < history.size(); i++) {
            Integer value = history.get(i).getNewCases();
            if (value != null && value > max) {
                max = value;
            }
        }
        return max > 0 ? max : 1;
    }
}
