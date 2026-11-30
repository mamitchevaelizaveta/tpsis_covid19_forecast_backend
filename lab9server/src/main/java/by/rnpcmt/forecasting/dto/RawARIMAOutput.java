package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawARIMAOutput(List<Double> predicted, double rmse, double mape, double aic) {

    @Override
    public List<Double> predicted() {
        return predicted;
    }

    @Override
    public double rmse() {
        return rmse;
    }

    @Override
    public double mape() {
        return mape;
    }

    @Override
    public double aic() {
        return aic;
    }
}