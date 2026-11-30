package by.rnpcmt.forecasting.integration;

import by.rnpcmt.forecasting.dto.RawARIMAOutput;
import by.rnpcmt.forecasting.dto.RawSIR;
import by.rnpcmt.forecasting.exception.ForecastingException;
import org.rosuda.REngine.*;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class JriConnector {

    private final REngine engine;

    public JriConnector(REngine engine) {
        this.engine = engine;
    }

    /** ARIMA-прогноз. Синхронизирован, т.к. Rengine не потокобезопасен. */
    public synchronized RawARIMAOutput callARIMA(List<Integer> tsValues,
                                                 int p, int d, int q, int horizon) {
        try {
            // 1. Загружаем вектор в R
            int[] arr = tsValues.stream().mapToInt(Integer::intValue).toArray();
            engine.assign("ts_values", new REXPInteger(arr));

            // 2. Вызываем функцию
            String cmd = String.format(
                    "arima_forecast(ts_values, %d, %d, %d, %d)", p, d, q, horizon);

            // Оборачиваем в try(), чтобы вытащить ошибку R, если что-то пойдет не так
            REXP result = engine.parseAndEval("try(" + cmd + ", silent=TRUE)");

            if (result.inherits("try-error")) {
                throw new ForecastingException("Ошибка в R (ARIMA): " + result.asString());
            }

            // 3. Извлекаем поля (через RList, как в SIR)
            try {
                RList resultList = result.asList();

                double[] predicted = resultList.at("predicted").asDoubles();
                double   rmse      = resultList.at("rmse").asDouble();
                double   mape      = resultList.at("mape").asDouble();
                double   aic       = resultList.at("aic").asDouble();

                return new RawARIMAOutput(toList(predicted), rmse, mape, aic);
            } catch (Exception e) {
                throw new ForecastingException("Ошибка извлечения данных ARIMA из ответа R: " + e.getMessage());
            }

        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            throw new ForecastingException("Ошибка ARIMA в R: " + e.getMessage());
        }
    }

    /** SIR-прогноз. */
    public synchronized RawSIR getSIR(List<Integer> tsValues,
                                      double beta, double gamma,
                                      double initialSusceptible, int horizon) {
        try {
            // 1. Передаем вектор исторических данных
            int[] arr = tsValues.stream().mapToInt(Integer::intValue).toArray();
            engine.assign("ts_values", new REXPInteger(arr));

            // 2. Передаем параметры
            engine.assign("beta", new REXPDouble(beta));
            engine.assign("gamma", new REXPDouble(gamma));
            engine.assign("s0", new REXPDouble(initialSusceptible));
            engine.assign("horizon", new REXPInteger(horizon));

            // 3. Вызываем функцию
            String cmd = "sir_forecast(ts_values, beta, gamma, s0, horizon)";

            // Оборачиваем вызов в try(), чтобы R вернул текст ошибки в Java, а не просто прервал соединение
            REXP result = engine.parseAndEval("try(" + cmd + ", silent=TRUE)");

            // 4. Проверяем, не вернулась ли ошибка
            if (result.inherits("try-error")) {
                // Выводим текст ошибки R в консоль IntelliJ
                System.err.println("ОШИБКА В R: " + result.asString());
                throw new ForecastingException("Ошибка в R: " + result.asString());
            }

            // 5. Проверяем результат на null
            if (result == null) {
                throw new ForecastingException("R вернул null вместо результата");
            }

            // 5. Извлекаем данные.
            try {
                // Приводим результат к RList (это интерфейс для работы со списками)
                RList resultList = result.asList();

                // Извлекаем элементы по именам, как в официальном примере Rserve
                double[] predicted = resultList.at("predicted").asDoubles();
                double[] infected = resultList.at("infected").asDoubles();
                double[] susceptible = resultList.at("susceptible").asDoubles();
                double[] recovered = resultList.at("recovered").asDoubles();
                double r0 = resultList.at("r0").asDouble();

                return new RawSIR(toList(predicted), toList(infected), toList(susceptible), toList(recovered), r0);
            } catch (Exception e) {
                throw new ForecastingException("Ошибка извлечения данных из ответа R: " + e.getMessage());
            }

        } catch (ForecastingException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ForecastingException("Ошибка SIR в R: " + e.getMessage());
        }
    }

    private static List<Double> toList(double[] arr) {
        List<Double> list = new ArrayList<>(arr.length);
        for (double v : arr) list.add(v);
        return list;
    }
}