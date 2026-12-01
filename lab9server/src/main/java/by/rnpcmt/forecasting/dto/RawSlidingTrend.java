package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawSlidingTrend(List<Double> predicted, double rmse, double mape, double mae, double aic) {
}
