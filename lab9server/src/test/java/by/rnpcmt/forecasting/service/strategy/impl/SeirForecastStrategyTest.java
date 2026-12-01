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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeirForecastStrategyTest {

    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private RegionRepository regionRepository;
    @Mock
    private JriConnector jriConnector;

    private SeirForecastStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new SeirForecastStrategy(factDataRepository, regionRepository, jriConnector);
    }

    @Test
    void exposesModelType() {
        assertEquals(ModelType.SEIR, strategy.getModelType());
    }

    @Test
    void validateRejectsNonPositiveCoefficients() {
        ForecastRequestDto alpha = request(2);
        alpha.putParametersItem("alpha", 0.0);
        ForecastRequestDto beta = request(2);
        beta.putParametersItem("beta", -1.0);

        assertThrows(InvalidParametersException.class, () -> strategy.validate(alpha));
        assertThrows(InvalidParametersException.class, () -> strategy.validate(beta));
    }

    @Test
    void forecastRejectsInsufficientHistory() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(29));

        assertThrows(InsufficientDataException.class, () -> strategy.forecast(request(2)));
    }

    @Test
    void forecastUsesDefaultsAndRecentMaxAsInfected() {
        List<FactData> facts = history(30);
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(facts);
        ForecastRequestDto request = request(2);
        request.putParametersItem("initialSusceptible", 1000.0);
        when(jriConnector.getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(1000.0), eq(0.0), eq(39.0), eq(2)))
                .thenReturn(new RawSEIR(List.of(10.0, 11.0), List.of(900.0, 890.0),
                        List.of(20.0, 25.0), List.of(30.0, 35.0), List.of(50.0, 50.0),
                        3.0, 2.0));

        ForecastResultDto result = strategy.forecast(request);

        assertEquals("SEIR", result.getModelType());
        assertEquals(List.of(10.0, 11.0), result.getPredictedValues());
        assertEquals(List.of(900.0, 890.0), result.getSusceptibleSeries());
        assertEquals(List.of(20.0, 25.0), result.getExposedSeries());
        assertEquals(List.of(30.0, 35.0), result.getInfectedSeries());
        assertEquals(List.of(50.0, 50.0), result.getRecoveredSeries());
        assertEquals(3.0, result.getR0());
        assertEquals(2.0, result.getRt());
        verifyNoInteractions(regionRepository);
    }

    @Test
    void forecastUsesExplicitInitialCompartments() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        ForecastRequestDto request = request(3);
        request.putParametersItem("initialSusceptible", 2000.0);
        request.putParametersItem("initialExposed", 5.0);
        request.putParametersItem("initialInfected", 10.0);
        when(jriConnector.getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(2000.0), eq(5.0), eq(10.0), eq(3)))
                .thenReturn(new RawSEIR(List.of(1.0, 2.0, 3.0), List.of(1.0), List.of(1.0),
                        List.of(1.0), List.of(1.0), 2.0, 1.0));

        strategy.forecast(request);

        verify(jriConnector).getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(2000.0), eq(5.0), eq(10.0), eq(3));
    }

    @Test
    void forecastUsesRegionPopulationWhenSusceptibleNotProvided() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        RegionData region = new RegionData();
        region.setId(1L);
        region.setPopulation(500_000L);
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region));
        when(jriConnector.getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(500_000.0), eq(0.0), eq(39.0), eq(2)))
                .thenReturn(new RawSEIR(List.of(1.0), List.of(1.0), List.of(1.0),
                        List.of(1.0), List.of(1.0), 2.0, 1.0));

        strategy.forecast(request(2));

        verify(regionRepository).findById(1L);
    }

    @Test
    void forecastRejectsUnknownRegion() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        when(regionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(InvalidParametersException.class, () -> strategy.forecast(request(2)));
    }

    @Test
    void forecastFallsBackToInitialInfectedWhenHistoryIsZero() {
        List<FactData> facts = history(30);
        facts.forEach(fact -> fact.setNewCases(0));
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(facts);
        ForecastRequestDto request = request(2);
        request.putParametersItem("initialSusceptible", 1000.0);
        when(jriConnector.getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(1000.0), eq(0.0), eq(1.0), eq(2)))
                .thenReturn(new RawSEIR(List.of(1.0), List.of(1.0), List.of(1.0),
                        List.of(1.0), List.of(1.0), 2.0, 1.0));

        strategy.forecast(request);

        verify(jriConnector, never()).getSEIR(anyList(), eq(0.3), eq(0.1), eq(0.2),
                eq(1000.0), eq(0.0), eq(0.0), eq(2));
    }

    private ForecastRequestDto request(Integer horizon) {
        ForecastRequestDto request = new ForecastRequestDto(
                ForecastRequestDto.ModelTypeEnum.SEIR, 1L, horizon);
        request.setRegionId(1L);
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
