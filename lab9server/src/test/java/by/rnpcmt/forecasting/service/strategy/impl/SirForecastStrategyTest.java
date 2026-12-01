package by.rnpcmt.forecasting.service.strategy.impl;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import by.rnpcmt.forecasting.dto.RawSIR;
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
class SirForecastStrategyTest {

    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private RegionRepository regionRepository;
    @Mock
    private JriConnector jriConnector;

    private SirForecastStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new SirForecastStrategy(factDataRepository, regionRepository, jriConnector);
    }

    @Test
    void exposesModelType() {
        assertEquals(ModelType.SIR, strategy.getModelType());
    }

    @Test
    void validateRejectsNonPositiveCoefficients() {
        ForecastRequestDto beta = request(2);
        beta.putParametersItem("beta", 0.0);
        ForecastRequestDto gamma = request(2);
        gamma.putParametersItem("gamma", -1.0);

        assertThrows(InvalidParametersException.class, () -> strategy.validate(beta));
        assertThrows(InvalidParametersException.class, () -> strategy.validate(gamma));
    }

    @Test
    void validateRejectsInvalidHorizon() {
        assertThrows(InvalidParametersException.class, () -> strategy.validate(request(0)));
    }

    @Test
    void forecastRejectsInsufficientHistory() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(29));

        assertThrows(InsufficientDataException.class, () -> strategy.forecast(request(2)));
        verify(jriConnector, never()).getSIR(anyList(), eq(0.3), eq(0.1), eq(1000.0), eq(2));
    }

    @Test
    void forecastUsesExplicitInitialSusceptible() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        ForecastRequestDto request = request(2);
        request.putParametersItem("initialSusceptible", 1000.0);
        when(jriConnector.getSIR(anyList(), eq(0.3), eq(0.1), eq(1000.0), eq(2)))
                .thenReturn(new RawSIR(List.of(10.0, 20.0), List.of(5.0, 8.0),
                        List.of(900.0, 850.0), List.of(95.0, 142.0), 3.0, 2.5));

        ForecastResultDto result = strategy.forecast(request);

        assertEquals("SIR", result.getModelType());
        assertEquals(List.of(10.0, 20.0), result.getPredictedValues());
        assertEquals(List.of(5.0, 8.0), result.getInfectedSeries());
        assertEquals(List.of(900.0, 850.0), result.getSusceptibleSeries());
        assertEquals(List.of(95.0, 142.0), result.getRecoveredSeries());
        assertEquals(3.0, result.getR0());
        assertEquals(2.5, result.getRt());
        assertEquals(30, result.getActualSeries().size());
        verifyNoInteractions(regionRepository);
    }

    @Test
    void forecastUsesRegionPopulationWhenSusceptibleNotProvided() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        RegionData region = new RegionData();
        region.setId(1L);
        region.setPopulation(1_500_000L);
        when(regionRepository.findById(1L)).thenReturn(Optional.of(region));
        when(jriConnector.getSIR(anyList(), eq(0.3), eq(0.1), eq(1_500_000.0), eq(2)))
                .thenReturn(new RawSIR(List.of(1.0), List.of(1.0), List.of(1.0),
                        List.of(1.0), 2.0, 1.0));

        strategy.forecast(request(2));

        verify(regionRepository).findById(1L);
    }

    @Test
    void forecastRejectsUnknownRegion() {
        when(factDataRepository.findByRegionIdOrderByDateAsc(1L)).thenReturn(history(30));
        when(regionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(InvalidParametersException.class, () -> strategy.forecast(request(2)));
    }

    private ForecastRequestDto request(Integer horizon) {
        ForecastRequestDto request = new ForecastRequestDto(
                ForecastRequestDto.ModelTypeEnum.SIR, 1L, horizon);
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
