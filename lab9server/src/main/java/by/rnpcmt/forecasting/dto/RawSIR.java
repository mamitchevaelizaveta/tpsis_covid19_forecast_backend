package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawSIR(List<Double> predicted, List<Double> infected,
                     List<Double> susceptible, List<Double> recovered,
                     double r0, double rt) {
}
