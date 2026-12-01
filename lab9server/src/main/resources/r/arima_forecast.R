# arima_forecast.R
# Вход:
#   ts_values        — numeric vector новых случаев (упорядочен по возрастанию даты)
#   p, d, q          — несезонные порядки ARIMA (0/0/0 включает авто-подбор)
#   P, D, Q          — сезонные порядки SARIMA (период 7 дней)
#   horizon          — горизонт прогноза (кол-во дней)
# Выход (list):
#   $predicted       — numeric[horizon], прогнозные значения
#   $fitted, $actual — предсказания и факт на историческом периоде (для метрик)
#   $rmse, $mape, $mae — метрики качества на историческом периоде
#   $aic, $bic       — информационные критерии модели

arima_forecast <- function(ts_values, p, d, q,
                           P = 0, D = 0, Q = 0,
                           horizon) {
  suppressPackageStartupMessages({
    library(forecast)
  })

  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  n <- length(ts_values)
  if (n < 20) stop("ARIMA: недостаточно данных (нужно >= 20)")
  if (p + q >= n) { p <- 0; q <- 1 }

  period <- 7
  ts_obj <- ts(ts_values, frequency = period)

  seasonal_order <- c(P, D, Q)
  use_seasonal <- any(seasonal_order > 0)

  if (p == 0 && d == 0 && q == 0 && !use_seasonal) {
    model <- auto.arima(ts_obj, stepwise = TRUE, approximation = FALSE)
  } else if (use_seasonal) {
    model <- Arima(
      ts_obj,
      order = c(p, d, q),
      seasonal = list(order = seasonal_order, period = period)
    )
  } else {
    model <- Arima(ts_obj, order = c(p, d, q))
  }

  fc <- forecast(model, h = horizon)
  predicted <- as.numeric(fc$mean)

  fitted_vals <- as.numeric(fitted(model))
  actual_vals <- as.numeric(ts_values)
  min_len <- min(length(fitted_vals), length(actual_vals))
  fitted_vals <- fitted_vals[1:min_len]
  actual_vals <- actual_vals[1:min_len]

  eps <- 1e-8
  rmse <- sqrt(mean((actual_vals - fitted_vals)^2, na.rm = TRUE))
  mae <- mean(abs(actual_vals - fitted_vals), na.rm = TRUE)
  mape <- mean(abs((actual_vals - fitted_vals) / pmax(abs(actual_vals), eps)), na.rm = TRUE) * 100

  list(
    predicted = predicted,
    fitted    = fitted_vals,
    actual    = actual_vals,
    rmse      = rmse,
    mape      = mape,
    mae       = mae,
    aic       = as.numeric(AIC(model)),
    bic       = as.numeric(BIC(model))
  )
}
