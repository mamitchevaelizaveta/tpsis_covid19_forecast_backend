package by.rnpcmt.forecasting.service.strategy;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.exception.InvalidParametersException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastSupportTest {

    @Mock
    private FactDataRepository repository;

    @Test
    void loadHistoryRejectsMissingRegion() {
        ForecastRequestDto request = new ForecastRequestDto();

        assertThrows(InvalidParametersException.class,
                () -> ForecastSupport.loadHistory(repository, request));
    }

    @Test
    void loadHistoryRejectsInvalidDateRange() {
        ForecastRequestDto request = new ForecastRequestDto();
        request.setRegionId(1L);
        request.setStartDate(LocalDate.of(2024, 2, 1));
        request.setEndDate(LocalDate.of(2024, 1, 1));

        assertThrows(InvalidParametersException.class,
                () -> ForecastSupport.loadHistory(repository, request));
    }

    @Test
    void loadHistoryUsesDateRangeWhenBothDatesPresent() {
        ForecastRequestDto request = new ForecastRequestDto();
        request.setRegionId(1L);
        request.setStartDate(LocalDate.of(2024, 1, 1));
        request.setEndDate(LocalDate.of(2024, 1, 31));
        List<FactData> facts = List.of(fact(10));
        when(repository.findByRegionAndDateRange(1L,
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31))).thenReturn(facts);

        assertEquals(facts, ForecastSupport.loadHistory(repository, request));
    }

    @Test
    void loadHistoryFallsBackToFullRegionHistory() {
        ForecastRequestDto request = new ForecastRequestDto();
        request.setRegionId(1L);
        List<FactData> facts = List.of(fact(10));
        when(repository.findByRegionIdOrderByDateAsc(1L)).thenReturn(facts);

        assertEquals(facts, ForecastSupport.loadHistory(repository, request));
        verify(repository).findByRegionIdOrderByDateAsc(1L);
    }

    @Test
    void seriesExtractsNewCases() {
        List<FactData> facts = List.of(fact(5), fact(7));

        assertEquals(List.of(5, 7), ForecastSupport.series(facts));
    }

    @Test
    void asDoublesReplacesNullsWithZero() {
        assertEquals(List.of(5.0, 0.0), ForecastSupport.asDoubles(Arrays.asList(5, null)));
    }

    @Test
    void paramHandlesNullMapAndMissingKey() {
        assertEquals(3.0, ForecastSupport.param(null, "x", 3.0));
        assertEquals(3.0, ForecastSupport.param(Map.of(), "x", 3.0));
        assertEquals(5.0, ForecastSupport.param(Map.of("x", 5.0), "x", 3.0));
    }

    @Test
    void validateHorizonAcceptsRange() {
        assertDoesNotThrow(() -> ForecastSupport.validateHorizon(1));
        assertDoesNotThrow(() -> ForecastSupport.validateHorizon(365));
    }

    @Test
    void validateHorizonRejectsInvalidValues() {
        assertThrows(InvalidParametersException.class, () -> ForecastSupport.validateHorizon(null));
        assertThrows(InvalidParametersException.class, () -> ForecastSupport.validateHorizon(0));
        assertThrows(InvalidParametersException.class, () -> ForecastSupport.validateHorizon(-1));
        assertThrows(InvalidParametersException.class, () -> ForecastSupport.validateHorizon(366));
    }

    @Test
    void boundsUseRmseMultiplier() {
        List<Double> values = List.of(10.0, 20.0);

        List<Double> lower = ForecastSupport.lowerBounds(values, 2.0, 1.96);
        List<Double> upper = ForecastSupport.upperBounds(values, 2.0, 1.96);

        assertEquals(List.of(6.08, 16.08), lower);
        assertEquals(List.of(13.92, 23.92), upper);
    }

    private FactData fact(Integer newCases) {
        FactData fact = new FactData();
        fact.setNewCases(newCases);
        fact.setDate(LocalDate.of(2024, 1, 1));
        return fact;
    }
}
