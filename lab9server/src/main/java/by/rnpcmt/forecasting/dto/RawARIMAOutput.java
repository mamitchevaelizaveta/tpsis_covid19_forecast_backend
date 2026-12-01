package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawARIMAOutput(List<Double> predicted, double rmse, double mape, double mae, double aic) {
}
