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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlidingTrendForecastStrategyTest {

    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private JriConnector jriConnector;

    private SlidingTrendForecastStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new SlidingTrendForecastStrategy(factDataRepository, jriConnector);
    }

    @Test
    void exposesModelType() {
        assertEquals(ModelType.SLIDING_TREND, strategy.getModelType());
    }

    @Test
    void validateAcceptsDefaultParameters() {
        strategy.validate(request(5, null));
    }

    @Test
    void validateRejectsInvalidWindow() {
        ForecastRequestDto request = request(5, null);
        request.putParametersItem("window", 1.0);

        assertThrows(InvalidParametersException.class, () -> strategy.validate(request));
    }

    @Test
    void validateRejectsConfidenceOutsideUnitInterval() {
        ForecastRequestDto zero = request(5, null);
        zero.putParametersItem("confidence", 0.0);
        ForecastRequestDto one = request(5, null);
        one.putParametersItem("confidence", 1.0);

        assertThrows(InvalidParametersException.class, () -> strategy.validate(zero));
        assertThrows(InvalidParametersException.class, () -> strategy.validate(one));
    }

    @Test
    void validateRejectsInvalidHorizon() {
        assertThrows(InvalidParametersException.class, () -> strategy.validate(request(0, null)));
    }

    @Test
    void forecastRejectsInsufficientHistory() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(2));

        assertThrows(InsufficientDataException.class, () -> strategy.forecast(request(2, null)));
        verify(jriConnector, never()).getSlidingTrend(anyList(), eq(7), eq(2), eq(0.95));
    }

    @Test
    void forecastMapsResultAndUsesDefaultWindow() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(10));
        when(jriConnector.getSlidingTrend(anyList(), eq(7), eq(2), eq(0.95)))
                .thenReturn(new RawSlidingTrend(List.of(11.0, 12.0), 1.5, 4.0, 1.0, 50.0));

        ForecastResultDto result = strategy.forecast(request(2, null));

        assertEquals("SLIDING_TREND", result.getModelType());
        assertEquals(List.of(11.0, 12.0), result.getPredictedValues());
        assertEquals(1.5, result.getRmse());
        assertEquals(4.0, result.getMape());
        assertEquals(1.0, result.getMae());
        assertEquals(50.0, result.getAic());
        assertEquals(10, result.getActualSeries().size());
    }

    @Test
    void forecastClampsWindowToHistorySize() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(5));
        ForecastRequestDto request = request(3, null);
        request.putParametersItem("window", 20.0);
        request.putParametersItem("confidence", 0.9);
        when(jriConnector.getSlidingTrend(anyList(), eq(5), eq(3), eq(0.9)))
                .thenReturn(new RawSlidingTrend(List.of(1.0, 2.0, 3.0), 0.5, 1.0, 0.5, 5.0));

        ForecastResultDto result = strategy.forecast(request);

        assertEquals(List.of(1.0, 2.0, 3.0), result.getPredictedValues());
    }

    private ForecastRequestDto request(Integer horizon, Long regionId) {
        ForecastRequestDto request = new ForecastRequestDto(
                ForecastRequestDto.ModelTypeEnum.SLIDING_TREND, regionId, horizon);
        if (regionId == null) {
            request.setRegionId(1L);
        }
        return request;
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
