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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastingServiceTest {

    @Mock
    private ForecastStrategyFactory strategyFactory;
    @Mock
    private ForecastRunRepository forecastRunRepository;
    @Mock
    private ForecastResultRepository forecastResultRepository;
    @Mock
    private ForecastModelRepository forecastModelRepository;
    @Mock
    private RegionRepository regionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ForecastStrategy strategy;

    private ForecastingService service;

    @BeforeEach
    void setUp() {
        service = new ForecastingService(strategyFactory, forecastRunRepository,
                forecastResultRepository, forecastModelRepository, regionRepository,
                userRepository, factDataRepository, notificationService);
    }

    @Test
    void buildForecastRejectsMissingModelType() {
        ForecastRequestDto request = new ForecastRequestDto();

        assertThrows(InvalidParametersException.class,
                () -> service.buildForecast(request, 7L));
    }

    @Test
    void buildForecastRejectsUnknownRegion() {
        ForecastRequestDto request = request();
        when(regionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.buildForecast(request, 7L));
    }

    @Test
    void buildForecastRejectsUnknownUser() {
        ForecastRequestDto request = request();
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(userRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.buildForecast(request, 7L));
    }

    @Test
    void buildForecastPropagatesValidationError() {
        ForecastRequestDto request = request();
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user()));
        when(strategyFactory.getStrategy(ModelType.SIR)).thenReturn(strategy);
        doThrow(new InvalidParametersException("bad")).when(strategy).validate(request);

        assertThrows(InvalidParametersException.class,
                () -> service.buildForecast(request, 7L));
        verify(strategy, never()).forecast(any());
        verify(forecastRunRepository, never()).save(any());
    }

    @Test
    void buildForecastNotifiesAndRethrowsStrategyFailure() {
        ForecastRequestDto request = request();
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user()));
        when(strategyFactory.getStrategy(ModelType.SIR)).thenReturn(strategy);
        when(strategy.forecast(request)).thenThrow(new RuntimeException("boom"));

        assertThrows(RuntimeException.class, () -> service.buildForecast(request, 7L));
        verify(notificationService).notifyForecastError("SIR", "Minsk", "boom");
        verify(forecastRunRepository, never()).save(any());
    }

    @Test
    void buildForecastRejectsMissingModelConfiguration() {
        ForecastRequestDto request = request();
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user()));
        when(strategyFactory.getStrategy(ModelType.SIR)).thenReturn(strategy);
        when(strategy.forecast(request)).thenReturn(resultDto());
        when(forecastModelRepository.findByModelType(ModelType.SIR)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.buildForecast(request, 7L));
    }

    @Test
    void buildForecastPersistsRunAndResultPoints() {
        ForecastRequestDto request = request();
        RegionData region = region();
        UserData user = user();
        ForecastModelData model = model();
        ForecastResultDto dto = resultDto();

        when(regionRepository.findById(1L)).thenReturn(Optional.of(region));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(strategyFactory.getStrategy(ModelType.SIR)).thenReturn(strategy);
        when(strategy.forecast(request)).thenReturn(dto);
        when(forecastModelRepository.findByModelType(ModelType.SIR)).thenReturn(Optional.of(model));
        when(forecastRunRepository.save(any(ForecastRunData.class))).thenAnswer(invocation -> {
            ForecastRunData run = invocation.getArgument(0);
            run.setId(10L);
            return run;
        });

        ForecastResultDto result = service.buildForecast(request, 7L);

        assertEquals(10L, result.getId());
        assertEquals("Minsk", result.getRegionName());
        assertNotNull(result.getCreatedDate());

        ArgumentCaptor<ForecastRunData> runCaptor = ArgumentCaptor.forClass(ForecastRunData.class);
        verify(forecastRunRepository).save(runCaptor.capture());
        ForecastRunData run = runCaptor.getValue();
        assertEquals(model, run.getModel());
        assertEquals(region, run.getRegion());
        assertEquals(user, run.getUser());
        assertEquals(2, run.getHorizon());
        assertEquals(1.0, run.getRmse());
        assertEquals(Map.of("susceptible", List.of(100.0, 90.0),
                "infected", List.of(10.0, 20.0)), run.getSeries());

        ArgumentCaptor<ForecastResultData> pointCaptor =
                ArgumentCaptor.forClass(ForecastResultData.class);
        verify(forecastResultRepository, times(2)).save(pointCaptor.capture());
        List<ForecastResultData> points = pointCaptor.getAllValues();
        assertEquals(LocalDate.of(2024, 1, 2), points.get(0).getForecastDate());
        assertEquals(10.0, points.get(0).getValue());
        assertEquals(8.0, points.get(0).getLowerBound());
        assertEquals(12.0, points.get(0).getUpperBound());
        assertEquals(LocalDate.of(2024, 1, 3), points.get(1).getForecastDate());

        verify(notificationService).notifyForecastCompleted("SIR", "Minsk");
    }

    @Test
    void buildForecastHandlesEmptyPredictedValues() {
        ForecastRequestDto request = request();
        ForecastResultDto dto = new ForecastResultDto();
        dto.setPredictedValues(null);

        when(regionRepository.findById(1L)).thenReturn(Optional.of(region()));
        when(userRepository.findById(7L)).thenReturn(Optional.of(user()));
        when(strategyFactory.getStrategy(ModelType.SIR)).thenReturn(strategy);
        when(strategy.forecast(request)).thenReturn(dto);
        when(forecastModelRepository.findByModelType(ModelType.SIR)).thenReturn(Optional.of(model()));
        when(forecastRunRepository.save(any(ForecastRunData.class))).thenAnswer(invocation -> {
            ForecastRunData run = invocation.getArgument(0);
            run.setId(10L);
            return run;
        });

        ForecastResultDto result = service.buildForecast(request, 7L);

        assertEquals(10L, result.getId());
        verify(forecastResultRepository, never()).save(any());
    }

    @Test
    void getHistoryUsesRegionAndUserFilter() {
        ForecastRunData run = run(10L);
        ForecastResultData point = point(LocalDate.of(2024, 1, 2), 10.0, 8.0, 12.0);
        when(forecastRunRepository.findByRegionIdAndUserIdOrderByCreatedAtDesc(1L, 7L))
                .thenReturn(List.of(run));
        when(forecastResultRepository.findFirstByRunIdOrderByForecastDateAsc(10L))
                .thenReturn(Optional.of(point));

        List<ForecastHistoryItemDto> history = service.getHistory(1L, 7L);

        assertEquals(1, history.size());
        assertEquals(10L, history.get(0).getId());
        assertEquals("Minsk", history.get(0).getRegionName());
        assertEquals("ARIMA", history.get(0).getModelType());
        assertEquals("analyst", history.get(0).getAnalystLogin());
        assertEquals(LocalDate.of(2024, 1, 2), history.get(0).getForecastDate());
        assertEquals(10.0, history.get(0).getValue());
    }

    @Test
    void getHistoryFallsBackToRunDateWhenNoResultExists() {
        ForecastRunData run = run(10L);
        when(forecastRunRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(run));
        when(forecastResultRepository.findFirstByRunIdOrderByForecastDateAsc(10L))
                .thenReturn(Optional.empty());

        List<ForecastHistoryItemDto> history = service.getHistory(null, null);

        assertEquals(run.getCreatedAt().toLocalDate(), history.get(0).getForecastDate());
    }

    @Test
    void getDetailsMapsRunAndSeries() {
        ForecastRunData run = run(10L);
        run.setSeries(Map.of("susceptible", List.of(100.0, 90.0),
                "infected", List.of(10.0, 20.0)));
        List<ForecastResultData> points = List.of(
                point(LocalDate.of(2024, 1, 2), 10.0, 8.0, 12.0),
                point(LocalDate.of(2024, 1, 3), 20.0, 18.0, 22.0));
        when(forecastRunRepository.findById(10L)).thenReturn(Optional.of(run));
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(10L)).thenReturn(points);

        ForecastResultDto dto = service.getDetails(10L);

        assertEquals(10L, dto.getId());
        assertEquals("ARIMA", dto.getModelType());
        assertEquals("Minsk", dto.getRegionName());
        assertEquals(List.of(10.0, 20.0), dto.getPredictedValues());
        assertEquals(List.of(8.0, 18.0), dto.getLowerBoundSeries());
        assertEquals(List.of(12.0, 22.0), dto.getUpperBoundSeries());
        assertEquals(List.of(100.0, 90.0), dto.getSusceptibleSeries());
        assertEquals(List.of(10.0, 20.0), dto.getInfectedSeries());
    }

    @Test
    void getVisualizationReturnsActualAndLatestForecast() {
        RegionData region = region();
        List<FactData> history = history(35);
        ForecastRunData run = run(10L);
        run.setSeries(Map.of("susceptible", List.of(100.0, 90.0)));
        List<ForecastResultData> points = List.of(
                point(LocalDate.of(2024, 2, 5), 10.0, 8.0, 12.0),
                point(LocalDate.of(2024, 2, 6), 20.0, 18.0, 22.0));
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region));
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history);
        when(forecastRunRepository.findFirstByRegionIdOrderByCreatedAtDesc(1L))
                .thenReturn(Optional.of(run));
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(10L)).thenReturn(points);

        ForecastVisualizationDataDto dto = service.getVisualization(1L);

        assertEquals("Minsk", dto.getRegionName());
        assertEquals(30, dto.getActualSeries().size());
        assertEquals(history.get(34).getDate(), dto.getLastActualDate());
        assertEquals(history.get(34).getNewCases(), dto.getLastActualCases());
        assertEquals(history.get(34).getNewDeaths(), dto.getLastActualDeaths());
        assertEquals(List.of(10.0, 20.0), dto.getPredictedSeries());
        assertEquals(List.of(100.0, 90.0), dto.getSusceptibleSeries());
    }

    @Test
    void getVisualizationRejectsUnknownRegion() {
        when(regionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getVisualization(1L));
    }

    @Test
    void findRunThrowsWhenMissing() {
        when(forecastRunRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findRun(99L));
    }

    private ForecastRequestDto request() {
        ForecastRequestDto request = new ForecastRequestDto(
                ForecastRequestDto.ModelTypeEnum.SIR, 1L, 2);
        request.setEndDate(LocalDate.of(2024, 1, 1));
        return request;
    }

    private ForecastResultDto resultDto() {
        ForecastResultDto dto = new ForecastResultDto();
        dto.setPredictedValues(List.of(10.0, 20.0));
        dto.setLowerBoundSeries(List.of(8.0, 18.0));
        dto.setUpperBoundSeries(List.of(12.0, 22.0));
        dto.setActualSeries(List.of(5.0, 6.0));
        dto.setSusceptibleSeries(List.of(100.0, 90.0));
        dto.setInfectedSeries(List.of(10.0, 20.0));
        dto.setRmse(1.0);
        dto.setMape(2.0);
        dto.setMae(0.5);
        dto.setAic(100.0);
        dto.setR0(3.0);
        dto.setRt(2.5);
        return dto;
    }

    private RegionData region() {
        RegionData region = new RegionData();
        region.setId(1L);
        region.setName("Minsk");
        region.setPopulation(1_000_000L);
        return region;
    }

    private UserData user() {
        UserData user = new UserData();
        user.setId(7L);
        user.setLogin("analyst");
        user.setRole("ANALYST");
        user.setStatus("ACTIVE");
        return user;
    }

    private ForecastModelData model() {
        ForecastModelData model = new ForecastModelData();
        model.setId(2L);
        model.setModelType(ModelType.SIR);
        return model;
    }

    private ForecastRunData run(Long id) {
        ForecastModelData historyModel = new ForecastModelData();
        historyModel.setModelType(ModelType.ARIMA);
        ForecastRunData run = new ForecastRunData();
        run.setId(id);
        run.setModel(historyModel);
        run.setRegion(region());
        run.setUser(user());
        run.setCreatedAt(LocalDateTime.of(2024, 1, 1, 12, 0));
        run.setHorizon(2);
        run.setRmse(1.0);
        run.setMape(2.0);
        run.setMae(0.5);
        run.setAic(100.0);
        return run;
    }

    private ForecastResultData point(LocalDate date, double value, double lower, double upper) {
        ForecastResultData point = new ForecastResultData();
        point.setForecastDate(date);
        point.setValue(value);
        point.setLowerBound(lower);
        point.setUpperBound(upper);
        return point;
    }

    private List<FactData> history(int size) {
        List<FactData> facts = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            FactData fact = new FactData();
            fact.setDate(LocalDate.of(2024, 1, 1).plusDays(i));
            fact.setNewCases(10 + i);
            fact.setNewDeaths(1);
            facts.add(fact);
        }
        return facts;
    }
}
