package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.controller.model.ForecastHistoryItemDto;
import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.controller.model.ForecastVisualizationDataDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ForecastModelData;
import by.rnpcmt.forecasting.data.entity.ForecastResultData;
import by.rnpcmt.forecasting.data.entity.ForecastRunData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.ForecastModelRepository;
import by.rnpcmt.forecasting.data.repository.ForecastResultRepository;
import by.rnpcmt.forecasting.data.repository.ForecastRunRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import by.rnpcmt.forecasting.exception.ResourceNotFoundException;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategyFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForecastingService {

    private final ForecastStrategyFactory strategyFactory;
    private final ForecastRunRepository forecastRunRepository;
    private final ForecastResultRepository forecastResultRepository;
    private final ForecastModelRepository forecastModelRepository;
    private final RegionRepository regionRepository;
    private final UserRepository userRepository;
    private final FactDataRepository factDataRepository;
    private final NotificationService notificationService;

    public ForecastingService(ForecastStrategyFactory strategyFactory,
                              ForecastRunRepository forecastRunRepository,
                              ForecastResultRepository forecastResultRepository,
                              ForecastModelRepository forecastModelRepository,
                              RegionRepository regionRepository,
                              UserRepository userRepository,
                              FactDataRepository factDataRepository,
                              NotificationService notificationService) {
        this.strategyFactory = strategyFactory;
        this.forecastRunRepository = forecastRunRepository;
        this.forecastResultRepository = forecastResultRepository;
        this.forecastModelRepository = forecastModelRepository;
        this.regionRepository = regionRepository;
        this.userRepository = userRepository;
        this.factDataRepository = factDataRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ForecastResultDto buildForecast(ForecastRequestDto request, Long userId) {
        if (request.getModelType() == null) {
            throw new InvalidParametersException("Не указан метод прогнозирования");
        }
        ModelType type = ModelType.valueOf(request.getModelType().name());
        RegionData region = regionRepository.findById(request.getRegionId())
                .orElseThrow(() -> new ResourceNotFoundException("Регион не найден"));
        UserData user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));

        ForecastStrategy strategy = strategyFactory.getStrategy(type);
        strategy.validate(request);

        ForecastResultDto resultDto;
        try {
            resultDto = strategy.forecast(request);
        } catch (RuntimeException e) {
            notificationService.notifyForecastError(type.name(), region.getName(), e.getMessage());
            throw e;
        }

        ForecastModelData model = forecastModelRepository.findByModelType(type)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Модель не найдена в справочнике: " + type));

        ForecastRunData run = new ForecastRunData();
        run.setModel(model);
        run.setRegion(region);
        run.setUser(user);
        run.setCreatedAt(LocalDateTime.now());
        run.setHorizon(request.getHorizon());
        run.setParameters(request.getParameters());
        run.setRmse(resultDto.getRmse());
        run.setMape(resultDto.getMape());
        run.setMae(resultDto.getMae());
        run.setAic(resultDto.getAic());
        run.setR0(resultDto.getR0());
        run.setRt(resultDto.getRt());

        Map<String, List<Double>> series = new LinkedHashMap<>();
        putIfPresent(series, "susceptible", resultDto.getSusceptibleSeries());
        putIfPresent(series, "exposed", resultDto.getExposedSeries());
        putIfPresent(series, "infected", resultDto.getInfectedSeries());
        putIfPresent(series, "recovered", resultDto.getRecoveredSeries());
        run.setSeries(series.isEmpty() ? null : series);

        run = forecastRunRepository.save(run);

        List<Double> predicted = resultDto.getPredictedValues() != null
                ? resultDto.getPredictedValues() : List.of();
        List<Double> lower = resultDto.getLowerBoundSeries();
        List<Double> upper = resultDto.getUpperBoundSeries();

        LocalDate baseDate = request.getEndDate() != null
                ? request.getEndDate() : LocalDate.now();

        for (int i = 0; i < predicted.size(); i++) {
            ForecastResultData point = new ForecastResultData();
            point.setRun(run);
            point.setForecastDate(baseDate.plusDays(i + 1));
            point.setValue(predicted.get(i));
            if (lower != null && i < lower.size()) {
                point.setLowerBound(lower.get(i));
            }
            if (upper != null && i < upper.size()) {
                point.setUpperBound(upper.get(i));
            }
            forecastResultRepository.save(point);
        }

        notificationService.notifyForecastCompleted(type.name(), region.getName());

        resultDto.setId(run.getId());
        resultDto.setRegionName(region.getName());
        resultDto.setCreatedDate(run.getCreatedAt());
        return resultDto;
    }

    @Transactional(readOnly = true)
    public List<ForecastHistoryItemDto> getHistory(Long regionId, Long userId) {
        List<ForecastRunData> runs;
        if (regionId != null && userId != null) {
            runs = forecastRunRepository.findByRegionIdAndUserIdOrderByCreatedAtDesc(regionId, userId);
        } else if (regionId != null) {
            runs = forecastRunRepository.findByRegionIdOrderByCreatedAtDesc(regionId);
        } else if (userId != null) {
            runs = forecastRunRepository.findByUserIdOrderByCreatedAtDesc(userId);
        } else {
            runs = forecastRunRepository.findAllByOrderByCreatedAtDesc();
        }

        List<ForecastHistoryItemDto> result = new ArrayList<>(runs.size());
        for (ForecastRunData run : runs) {
            ForecastHistoryItemDto item = new ForecastHistoryItemDto();
            item.setId(run.getId());
            item.setRegionName(run.getRegion().getName());
            item.setModelType(run.getModel().getModelType().name());
            item.setAnalystLogin(run.getUser().getLogin());

            forecastResultRepository.findFirstByRunIdOrderByForecastDateAsc(run.getId())
                    .ifPresent(point -> {
                        item.setForecastDate(point.getForecastDate());
                        item.setValue(point.getValue());
                    });
            if (item.getForecastDate() == null) {
                item.setForecastDate(run.getCreatedAt().toLocalDate());
            }
            result.add(item);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ForecastResultDto getDetails(Long runId) {
        ForecastRunData run = findRun(runId);
        List<ForecastResultData> points =
                forecastResultRepository.findByRunIdOrderByForecastDateAsc(runId);

        ForecastResultDto dto = new ForecastResultDto();
        dto.setId(run.getId());
        dto.setModelType(run.getModel().getModelType().name());
        dto.setRegionName(run.getRegion().getName());
        dto.setCreatedDate(run.getCreatedAt());
        dto.setRmse(run.getRmse());
        dto.setMape(run.getMape());
        dto.setMae(run.getMae());
        dto.setAic(run.getAic());
        dto.setR0(run.getR0());
        dto.setRt(run.getRt());

        List<Double> predicted = new ArrayList<>(points.size());
        List<Double> lower = new ArrayList<>(points.size());
        List<Double> upper = new ArrayList<>(points.size());
        for (ForecastResultData point : points) {
            predicted.add(point.getValue());
            lower.add(point.getLowerBound());
            upper.add(point.getUpperBound());
        }
        dto.setPredictedValues(predicted);
        dto.setLowerBoundSeries(lower);
        dto.setUpperBoundSeries(upper);

        Map<String, List<Double>> series = run.getSeries();
        if (series != null) {
            dto.setSusceptibleSeries(series.get("susceptible"));
            dto.setExposedSeries(series.get("exposed"));
            dto.setInfectedSeries(series.get("infected"));
            dto.setRecoveredSeries(series.get("recovered"));
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public ForecastVisualizationDataDto getVisualization(Long regionId) {
        RegionData region = regionRepository.findById(regionId)
                .orElseThrow(() -> new ResourceNotFoundException("Регион не найден"));

        ForecastVisualizationDataDto dto = new ForecastVisualizationDataDto();
        dto.setRegionName(region.getName());

        List<FactData> history = factDataRepository.findByRegionIdOrderByDateAsc(regionId);
        int from = Math.max(0, history.size() - 30);
        List<Double> actual = new ArrayList<>();
        for (int i = from; i < history.size(); i++) {
            Integer value = history.get(i).getNewCases();
            actual.add(value != null ? value.doubleValue() : 0.0);
        }
        dto.setActualSeries(actual);

        if (!history.isEmpty()) {
            FactData last = history.get(history.size() - 1);
            dto.setLastActualDate(last.getDate());
            dto.setLastActualCases(last.getNewCases());
            dto.setLastActualDeaths(last.getNewDeaths());
        }

        forecastRunRepository.findFirstByRegionIdOrderByCreatedAtDesc(regionId)
                .ifPresent(run -> {
                    List<ForecastResultData> points =
                            forecastResultRepository.findByRunIdOrderByForecastDateAsc(run.getId());
                    List<Double> predicted = new ArrayList<>(points.size());
                    List<Double> lower = new ArrayList<>(points.size());
                    List<Double> upper = new ArrayList<>(points.size());
                    for (ForecastResultData point : points) {
                        predicted.add(point.getValue());
                        lower.add(point.getLowerBound());
                        upper.add(point.getUpperBound());
                    }
                    dto.setPredictedSeries(predicted);
                    dto.setLowerBoundSeries(lower);
                    dto.setUpperBoundSeries(upper);

                    Map<String, List<Double>> series = run.getSeries();
                    if (series != null) {
                        dto.setSusceptibleSeries(series.get("susceptible"));
                        dto.setExposedSeries(series.get("exposed"));
                        dto.setInfectedSeries(series.get("infected"));
                        dto.setRecoveredSeries(series.get("recovered"));
                    }
                });

        return dto;
    }

    private static void putIfPresent(Map<String, List<Double>> target, String key, List<Double> values) {
        if (values != null && !values.isEmpty()) {
            target.put(key, values);
        }
    }

    @Transactional(readOnly = true)
    public ForecastRunData findRun(Long runId) {
        return forecastRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("Прогноз не найден: " + runId));
    }
}
