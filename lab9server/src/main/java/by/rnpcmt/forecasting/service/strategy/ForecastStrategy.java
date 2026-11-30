package by.rnpcmt.forecasting.service.strategy;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.ModelType;

public interface ForecastStrategy {
    ModelType getModelType();
    void validate(ForecastRequestDto request);
    ForecastResultDto forecast(ForecastRequestDto request);
}