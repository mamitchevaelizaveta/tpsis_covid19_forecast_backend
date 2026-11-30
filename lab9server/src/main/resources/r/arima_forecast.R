# arima_forecast.R
# Вход:
#   ts_values  — numeric vector новых случаев (упорядочен по возрастанию даты)
#   p, d, q    — порядки ARIMA (можно 0/0/0 для авто-подбора)
#   horizon    — горизонт прогноза (кол-во дней)
# Выход (list):
#   $predicted    — numeric[horizon], прогнозные значения
#   $fitted       — numeric, предсказания на историческом периоде (для метрик)
#   $actual       — numeric, фактические значения (для метрик)
#   $rmse, $mape  — метрики качества на историческом периоде
#   $aic, $bic    — информационные критерии модели

arima_forecast <- function(ts_values, p, d, q, horizon) {
  suppressPackageStartupMessages({
    library(forecast)
  })

  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  # Если данных меньше, чем нужно для оценки, — уменьшаем порядки
  n <- length(ts_values)
  if (n < 20) stop("ARIMA: недостаточно данных (нужно >= 20)")
  if (p + q >= n) { p <- 0; q <- 1 }

  # Если p=d=q=0 — используем auto.arima, иначе фиксированные порядки
  ts_obj <- ts(ts_values, frequency = 7)

  if (p == 0 && d == 0 && q == 0) {
    model <- auto.arima(ts_obj, stepwise = TRUE, approximation = FALSE)
  } else {
    model <- Arima(ts_obj, order = c(p, d, q))
  }

  # Прогноз
  fc <- forecast(model, h = horizon)
  predicted <- as.numeric(fc$mean)

  # Fitted-значения и фактические для метрик (сдвиг на 1, чтобы сравнивать на одном периоде)
  fitted_vals <- as.numeric(fitted(model))
  actual_vals <- as.numeric(ts_values)
  min_len <- min(length(fitted_vals), length(actual_vals))
  fitted_vals <- fitted_vals[1:min_len]
  actual_vals <- actual_vals[1:min_len]

  # Метрики (защита от деления на ноль в MAPE)
  rmse <- sqrt(mean((actual_vals - fitted_vals)^2, na.rm = TRUE))
  eps <- 1e-8
  mape <- mean(abs((actual_vals - fitted_vals) / pmax(abs(actual_vals), eps)), na.rm = TRUE) * 100

  list(
    predicted = predicted,
    fitted    = fitted_vals,
    actual    = actual_vals,
    rmse      = rmse,
    mape      = mape,
    aic       = as.numeric(AIC(model)),
    bic       = as.numeric(BIC(model))
  )
}