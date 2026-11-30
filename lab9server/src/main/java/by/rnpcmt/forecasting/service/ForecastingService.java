package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.controller.model.ForecastRequestDto;
import by.rnpcmt.forecasting.controller.model.ForecastResultDto;
import by.rnpcmt.forecasting.data.entity.*;
import by.rnpcmt.forecasting.data.repository.*;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategy;
import by.rnpcmt.forecasting.service.strategy.ForecastStrategyFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ForecastingService {

    private final ForecastStrategyFactory strategyFactory;
    private final ForecastResultRepository forecastResultRepository;
    private final ForecastModelRepository forecastModelRepository;
    private final RegionRepository regionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ForecastingService(ForecastStrategyFactory strategyFactory,
                              ForecastResultRepository forecastResultRepository,
                              ForecastModelRepository forecastModelRepository,
                              RegionRepository regionRepository,
                              UserRepository userRepository,
                              NotificationService notificationService) {
        this.strategyFactory = strategyFactory;
        this.forecastResultRepository = forecastResultRepository;
        this.forecastModelRepository = forecastModelRepository;
        this.regionRepository = regionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ForecastResultDto buildForecast(ForecastRequestDto request, Long userId) {
        ModelType type = ModelType.valueOf(request.getModelType().name());
        ForecastStrategy strategy = strategyFactory.getStrategy(type);

        strategy.validate(request);
        ForecastResultDto resultDto = strategy.forecast(request);

        ForecastModelData model = forecastModelRepository.findByModelType(type)
                .orElseThrow(() -> new RuntimeException("Модель не найдена в справочнике: " + type));
        RegionData region = regionRepository.findById(request.getRegionId())
                .orElseThrow(() -> new RuntimeException("Регион не найден"));
        UserData user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        for (int i = 0; i < resultDto.getPredictedValues().size(); i++) {
            ForecastResultData entity = new ForecastResultData();
            entity.setModel(model);
            entity.setRegion(region);
            entity.setUser(user);
            entity.setForecastDate(request.getStartDate().plusDays(i));
            entity.setValue(resultDto.getPredictedValues().get(i));  // List<Double> -> Double -> поле Double в сущности
            forecastResultRepository.save(entity);
        }

        notificationService.notifyForecastCompleted(type.name(), region.getName());

        return resultDto;
    }
}