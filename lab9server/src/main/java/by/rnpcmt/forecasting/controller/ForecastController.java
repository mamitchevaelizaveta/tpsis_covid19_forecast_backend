package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.ForecastApi;
import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.service.ForecastingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ForecastController implements ForecastApi {

    private final ForecastingService forecastingService;

    public ForecastController(ForecastingService forecastingService) {
        this.forecastingService = forecastingService;
    }

    @Override
    public ResponseEntity<ForecastResultDto> forecastPost(ForecastRequestDto request) {
        // TODO: взять userId из SecurityContext после подключения Spring Security
        Long userId = 1L;
        return ResponseEntity.ok(forecastingService.buildForecast(request, userId));
    }
}