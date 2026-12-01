package by.rnpcmt.forecasting.service.strategy;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.exception.InvalidParametersException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ForecastSupport {

    private ForecastSupport() {
    }

    public static List<FactData> loadHistory(FactDataRepository repository, ForecastRequestDto request) {
        if (request.getRegionId() == null) {
            throw new InvalidParametersException("Не указан регион");
        }
        if (request.getStartDate() != null && request.getEndDate() != null) {
            if (request.getStartDate().isAfter(request.getEndDate())) {
                throw new InvalidParametersException("Дата начала позже даты окончания");
            }
            return repository.findByRegionAndDateRange(
                    request.getRegionId(), request.getStartDate(), request.getEndDate());
        }
        return repository.findByRegionIdOrderByDateAsc(request.getRegionId());
    }

    public static List<Integer> series(List<FactData> history) {
        List<Integer> series = new ArrayList<>(history.size());
        for (FactData fact : history) {
            series.add(fact.getNewCases());
        }
        return series;
    }

    public static List<Double> asDoubles(List<Integer> series) {
        List<Double> result = new ArrayList<>(series.size());
        for (Integer value : series) {
            result.add(value != null ? value.doubleValue() : 0.0);
        }
        return result;
    }

    public static double param(Map<String, Double> parameters, String key, double defaultValue) {
        if (parameters == null) {
            return defaultValue;
        }
        Double value = parameters.get(key);
        return value != null ? value : defaultValue;
    }

    public static void validateHorizon(Integer horizon) {
        if (horizon == null || horizon <= 0 || horizon > 365) {
            throw new InvalidParametersException("Горизонт прогнозирования должен быть в диапазоне 1..365");
        }
    }

    public static List<Double> lowerBounds(List<Double> values, double rmse, double multiplier) {
        List<Double> bounds = new ArrayList<>(values.size());
        for (Double value : values) {
            bounds.add(value - multiplier * rmse);
        }
        return bounds;
    }

    public static List<Double> upperBounds(List<Double> values, double rmse, double multiplier) {
        List<Double> bounds = new ArrayList<>(values.size());
        for (Double value : values) {
            bounds.add(value + multiplier * rmse);
        }
        return bounds;
    }
}
