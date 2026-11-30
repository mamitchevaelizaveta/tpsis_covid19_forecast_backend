package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawSIR(List<Double> predicted, List<Double> infected,
                     List<Double> susceptible, List<Double> recovered, double r0) {

    @Override
    public List<Double> predicted() {
        return predicted;
    }

    @Override
    public List<Double> infected() {
        return infected;
    }

    @Override
    public List<Double> susceptible() {
        return susceptible;
    }

    @Override
    public List<Double> recovered() {
        return recovered;
    }

    @Override
    public double r0() {
        return r0;
    }
}