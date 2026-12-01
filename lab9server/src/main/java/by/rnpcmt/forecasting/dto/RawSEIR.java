package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawSEIR(List<Double> predicted, List<Double> susceptible,
                      List<Double> exposed, List<Double> infected, List<Double> recovered,
                      double r0, double rt) {
}
