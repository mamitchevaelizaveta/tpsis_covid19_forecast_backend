package by.rnpcmt.forecasting.dto;

import java.util.List;

public record RawSIS(List<Double> predicted, List<Double> susceptible,
                     List<Double> infected, double r0, double rt) {
}
