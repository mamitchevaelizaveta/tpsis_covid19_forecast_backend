package by.rnpcmt.forecasting.config;

import org.rosuda.REngine.REXP;
import org.rosuda.REngine.REngine;
import org.rosuda.REngine.Rserve.RConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@Configuration
public class RJriConfig {

    @Bean(destroyMethod = "close")
    public REngine rEngine() throws Exception {
        RConnection connection = new RConnection("127.0.0.1", 6311);

        // 1. Сначала меняем рабочую директорию Rserve на папку с ресурсами
//    ВНИМАНИЕ: путь должен быть реальным, без кириллицы и пробелов!
//    Скопируйте скрипты в простую папку, например C:/rscripts/
        connection.eval("setwd('D:/rscripts')");

// 2. Загружаем скрипты по имени файла
        connection.eval("source('arima_forecast.R', encoding = 'UTF-8')");
        connection.eval("source('sir_forecast.R', encoding = 'UTF-8')");

        // Проверка, что функция sir_forecast определена в среде Rserve
        REXP SIRExists = connection.eval("exists('sir_forecast')");
        System.out.println("Function sir_forecast exists: " + SIRExists.asInteger());

        REXP ARIMAExists = connection.eval("exists('arima_forecast')");
        System.out.println("Function arima_forecast exists: " + ARIMAExists.asInteger());

        return connection;
    }
}