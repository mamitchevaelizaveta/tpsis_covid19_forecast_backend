package by.rnpcmt.forecasting.config;

import org.rosuda.REngine.REXP;
import org.rosuda.REngine.REngine;
import org.rosuda.REngine.Rserve.RConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RJriConfig {

    @Bean(destroyMethod = "close")
    public REngine rEngine() throws Exception {
        RConnection connection = new RConnection("127.0.0.1", 6311);

        // ВНИМАНИЕ: путь должен быть реальным, без кириллицы и пробелов.
        // Скопируйте скрипты из src/main/resources/r в эту папку.
        connection.eval("setwd('D:/rscripts')");

        connection.eval("source('arima_forecast.R', encoding = 'UTF-8')");
        connection.eval("source('sir_forecast.R', encoding = 'UTF-8')");
        connection.eval("source('seir_forecast.R', encoding = 'UTF-8')");
        connection.eval("source('sis_forecast.R', encoding = 'UTF-8')");
        connection.eval("source('sliding_trend.R', encoding = 'UTF-8')");

        for (String function : new String[]{
                "arima_forecast", "sir_forecast", "seir_forecast",
                "sis_forecast", "sliding_trend_forecast"}) {
            REXP exists = connection.eval("exists('" + function + "')");
            System.out.println("Function " + function + " exists: " + exists.asInteger());
        }

        return connection;
    }
}
