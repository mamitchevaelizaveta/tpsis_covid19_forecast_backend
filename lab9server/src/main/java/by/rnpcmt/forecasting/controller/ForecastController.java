package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.ForecastApi;
import by.rnpcmt.forecasting.controller.model.ForecastHistoryItemDto;
import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.controller.model.ForecastVisualizationDataDto;
import by.rnpcmt.forecasting.security.SecurityUtils;
import by.rnpcmt.forecasting.service.ForecastingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ForecastController implements ForecastApi {

    private final ForecastingService forecastingService;

    public ForecastController(ForecastingService forecastingService) {
        this.forecastingService = forecastingService;
    }

    @Override
    public ResponseEntity<ForecastResultDto> forecastPost(ForecastRequestDto request) {
        Long userId = SecurityUtils.currentUserId();
        return ResponseEntity.ok(forecastingService.buildForecast(request, userId));
    }

    @Override
    public ResponseEntity<List<ForecastHistoryItemDto>> forecastHistoryGet(Long regionId, Long userId) {
        return ResponseEntity.ok(forecastingService.getHistory(regionId, userId));
    }

    @Override
    public ResponseEntity<ForecastVisualizationDataDto> forecastVisualizationRegionIdGet(Long regionId) {
        return ResponseEntity.ok(forecastingService.getVisualization(regionId));
    }

    @Override
    public ResponseEntity<ForecastResultDto> forecastIdGet(Long id) {
        return ResponseEntity.ok(forecastingService.getDetails(id));
    }
}
