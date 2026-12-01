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
class ArimaForecastStrategyTest {

    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private JriConnector jriConnector;

    private ArimaForecastStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new ArimaForecastStrategy(factDataRepository, jriConnector);
    }

    @Test
    void exposesModelType() {
        assertEquals(ModelType.ARIMA, strategy.getModelType());
    }

    @Test
    void validateAcceptsDefaultParameters() {
        strategy.validate(request(7, null));
    }

    @Test
    void validateRejectsInvalidHorizon() {
        assertThrows(InvalidParametersException.class, () -> strategy.validate(request(0, null)));
    }

    @Test
    void validateRejectsNegativeOrders() {
        ForecastRequestDto request = request(7, null);
        request.putParametersItem("p", -1.0);

        assertThrows(InvalidParametersException.class, () -> strategy.validate(request));
    }

    @Test
    void forecastRejectsInsufficientHistory() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(19));

        assertThrows(InsufficientDataException.class, () -> strategy.forecast(request(2, null)));
        verify(jriConnector, never()).callARIMA(anyList(), eq(1), eq(1), eq(1),
                eq(0), eq(0), eq(0), eq(2));
    }

    @Test
    void forecastMapsRResultAndBounds() {
        List<FactData> facts = history(20);
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(facts);
        when(jriConnector.callARIMA(anyList(), eq(1), eq(1), eq(1), eq(0), eq(0), eq(0), eq(2)))
                .thenReturn(new RawARIMAOutput(List.of(10.0, 20.0), 2.0, 5.0, 1.0, 100.0));

        ForecastResultDto result = strategy.forecast(request(2, null));

        assertEquals("ARIMA", result.getModelType());
        assertEquals(List.of(10.0, 20.0), result.getPredictedValues());
        assertEquals(List.of(6.08, 16.08), result.getLowerBoundSeries());
        assertEquals(List.of(13.92, 23.92), result.getUpperBoundSeries());
        assertEquals(2.0, result.getRmse());
        assertEquals(5.0, result.getMape());
        assertEquals(1.0, result.getMae());
        assertEquals(100.0, result.getAic());
        assertEquals(20, result.getActualSeries().size());
    }

    @Test
    void forecastUsesCustomOrders() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(20));
        ForecastRequestDto request = request(3, null);
        request.putParametersItem("p", 2.0);
        request.putParametersItem("d", 0.0);
        request.putParametersItem("q", 3.0);
        request.putParametersItem("P", 1.0);
        request.putParametersItem("D", 1.0);
        request.putParametersItem("Q", 1.0);
        when(jriConnector.callARIMA(anyList(), eq(2), eq(0), eq(3), eq(1), eq(1), eq(1), eq(3)))
                .thenReturn(new RawARIMAOutput(List.of(1.0, 2.0, 3.0), 1.0, 2.0, 1.0, 10.0));

        ForecastResultDto result = strategy.forecast(request);

        assertEquals(List.of(1.0, 2.0, 3.0), result.getPredictedValues());
    }

    private ForecastRequestDto request(Integer horizon, Long regionId) {
        ForecastRequestDto request = new ForecastRequestDto(
                ForecastRequestDto.ModelTypeEnum.ARIMA, regionId, horizon);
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
