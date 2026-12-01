package by.rnpcmt.forecasting.integration;

import by.rnpcmt.forecasting.dto.RawARIMAOutput;
import by.rnpcmt.forecasting.dto.RawSEIR;
import by.rnpcmt.forecasting.dto.RawSIR;
import by.rnpcmt.forecasting.dto.RawSIS;
import by.rnpcmt.forecasting.dto.RawSlidingTrend;
import by.rnpcmt.forecasting.exception.ForecastingException;
import org.rosuda.REngine.REXP;
import org.rosuda.REngine.REXPInteger;
import org.rosuda.REngine.REXPDouble;
import org.rosuda.REngine.REngine;
import org.rosuda.REngine.RList;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class JriConnector {

    private final REngine engine;

    public JriConnector(REngine engine) {
        this.engine = engine;
    }

    public synchronized RawARIMAOutput callARIMA(List<Integer> tsValues,
                                                 int p, int d, int q,
                                                 int seasonalP, int seasonalD, int seasonalQ,
                                                 int horizon) {
        try {
            engine.assign("ts_values", new REXPInteger(toIntArray(tsValues)));
            String cmd = String.format(Locale.ROOT,
                    "arima_forecast(ts_values, %d, %d, %d, %d, %d, %d, %d)",
                    p, d, q, seasonalP, seasonalD, seasonalQ, horizon);
            RList resultList = evalList(cmd, "ARIMA");

            double[] predicted = resultList.at("predicted").asDoubles();
            double rmse = getDouble(resultList, "rmse", 0.0);
            double mape = getDouble(resultList, "mape", 0.0);
            double mae = getDouble(resultList, "mae", 0.0);
            double aic = getDouble(resultList, "aic", 0.0);
            return new RawARIMAOutput(toList(predicted), rmse, mape, mae, aic);
        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка ARIMA в R: " + e.getMessage());
        }
    }

    public synchronized RawSIR getSIR(List<Integer> tsValues,
                                      double beta, double gamma,
                                      double initialSusceptible, int horizon) {
        try {
            engine.assign("ts_values", new REXPInteger(toIntArray(tsValues)));
            engine.assign("beta", new REXPDouble(beta));
            engine.assign("gamma", new REXPDouble(gamma));
            engine.assign("s0", new REXPDouble(initialSusceptible));
            engine.assign("horizon", new REXPInteger(horizon));

            RList resultList = evalList("sir_forecast(ts_values, beta, gamma, s0, horizon)", "SIR");

            double[] predicted = resultList.at("predicted").asDoubles();
            double[] infected = resultList.at("infected").asDoubles();
            double[] susceptible = resultList.at("susceptible").asDoubles();
            double[] recovered = resultList.at("recovered").asDoubles();
            double r0 = getDouble(resultList, "r0", beta / gamma);
            double rt = getDouble(resultList, "rt", r0);
            return new RawSIR(toList(predicted), toList(infected), toList(susceptible),
                    toList(recovered), r0, rt);
        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка SIR в R: " + e.getMessage());
        }
    }

    public synchronized RawSEIR getSEIR(List<Integer> tsValues,
                                        double beta, double gamma, double alpha,
                                        double initialSusceptible, double initialExposed,
                                        double initialInfected, int horizon) {
        try {
            engine.assign("ts_values", new REXPInteger(toIntArray(tsValues)));
            engine.assign("beta", new REXPDouble(beta));
            engine.assign("gamma", new REXPDouble(gamma));
            engine.assign("alpha", new REXPDouble(alpha));
            engine.assign("s0", new REXPDouble(initialSusceptible));
            engine.assign("e0", new REXPDouble(initialExposed));
            engine.assign("i0", new REXPDouble(initialInfected));
            engine.assign("horizon", new REXPInteger(horizon));

            RList resultList = evalList(
                    "seir_forecast(ts_values, beta, gamma, alpha, s0, e0, i0, horizon)", "SEIR");

            double[] predicted = resultList.at("predicted").asDoubles();
            double[] susceptible = resultList.at("susceptible").asDoubles();
            double[] exposed = resultList.at("exposed").asDoubles();
            double[] infected = resultList.at("infected").asDoubles();
            double[] recovered = resultList.at("recovered").asDoubles();
            double r0 = getDouble(resultList, "r0", beta / gamma);
            double rt = getDouble(resultList, "rt", r0);
            return new RawSEIR(toList(predicted), toList(susceptible), toList(exposed),
                    toList(infected), toList(recovered), r0, rt);
        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка SEIR в R: " + e.getMessage());
        }
    }

    public synchronized RawSIS getSIS(List<Integer> tsValues,
                                      double beta, double gamma,
                                      double initialSusceptible, int horizon) {
        try {
            engine.assign("ts_values", new REXPInteger(toIntArray(tsValues)));
            engine.assign("beta", new REXPDouble(beta));
            engine.assign("gamma", new REXPDouble(gamma));
            engine.assign("s0", new REXPDouble(initialSusceptible));
            engine.assign("horizon", new REXPInteger(horizon));

            RList resultList = evalList("sis_forecast(ts_values, beta, gamma, s0, horizon)", "SIS");

            double[] predicted = resultList.at("predicted").asDoubles();
            double[] susceptible = resultList.at("susceptible").asDoubles();
            double[] infected = resultList.at("infected").asDoubles();
            double r0 = getDouble(resultList, "r0", beta / gamma);
            double rt = getDouble(resultList, "rt", r0);
            return new RawSIS(toList(predicted), toList(susceptible), toList(infected), r0, rt);
        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка SIS в R: " + e.getMessage());
        }
    }

    public synchronized RawSlidingTrend getSlidingTrend(List<Integer> tsValues,
                                                        int window, int horizon,
                                                        double confidenceLevel) {
        try {
            engine.assign("ts_values", new REXPInteger(toIntArray(tsValues)));
            String cmd = String.format(Locale.ROOT,
                    "sliding_trend_forecast(ts_values, %d, %d, %.6f)",
                    window, horizon, confidenceLevel);
            RList resultList = evalList(cmd, "SLIDING_TREND");

            double[] predicted = resultList.at("predicted").asDoubles();
            double rmse = getDouble(resultList, "rmse", 0.0);
            double mape = getDouble(resultList, "mape", 0.0);
            double mae = getDouble(resultList, "mae", 0.0);
            double aic = getDouble(resultList, "aic", 0.0);
            return new RawSlidingTrend(toList(predicted), rmse, mape, mae, aic);
        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка скользящего тренда в R: " + e.getMessage());
        }
    }

    private RList evalList(String command, String modelName) throws Exception {
        REXP result = engine.parseAndEval("try(" + command + ", silent=TRUE)");
        if (result == null) {
            throw new ForecastingException(modelName + ": R вернул null");
        }
        if (result.inherits("try-error")) {
            throw new ForecastingException("Ошибка в R (" + modelName + "): " + result.asString());
        }
        try {
            return result.asList();
        } catch (Exception e) {
            throw new ForecastingException(
                    modelName + ": не удалось разобрать результат R: " + e.getMessage());
        }
    }

    private static double getDouble(RList list, String key, double defaultValue) {
        try {
            REXP value = list.at(key);
            if (value == null) {
                return defaultValue;
            }
            return value.asDouble();
        } catch (Exception e) {
            return defaultValue;
        }
    }

    private static int[] toIntArray(List<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).toArray();
    }

    private static List<Double> toList(double[] arr) {
        List<Double> list = new ArrayList<>(arr.length);
        for (double v : arr) {
            list.add(v);
        }
        return list;
    }
}
