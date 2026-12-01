# sliding_trend.R
# Вход:
#   ts_values  — numeric vector новых случаев (исторические)
#   window     — длина скользящего окна (дней)
#   horizon    — горизонт прогноза (дней)
#   confidence — доверительная вероятность (например, 0.95)
# Выход (list):
#   $predicted — numeric[horizon], прогноз по локальному линейному тренду
#   $rmse, $mape, $mae — метрики скользящей модели на истории
#   $aic       — информационный критерий
#   $confidence — доверительная вероятность

sliding_trend_forecast <- function(ts_values, window, horizon, confidence) {
  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  n <- length(ts_values)
  if (n < 3) stop("Скользящий тренд: недостаточно данных (нужно >= 3)")

  window <- as.integer(window)
  if (is.na(window) || window < 2) window <- 2
  if (window > n) window <- n

  if (is.na(confidence) || confidence <= 0 || confidence >= 1) confidence <- 0.95

  # In-sample fitted значения: среднее по предыдущему окну
  fitted <- rep(NA_real_, n)
  if (n > window) {
    for (i in (window + 1):n) {
      fitted[i] <- mean(ts_values[(i - window):(i - 1)])
    }
  }

  idx <- which(!is.na(fitted))
  if (length(idx) > 0) {
    actual <- ts_values[idx]
    fit <- fitted[idx]
    resid <- actual - fit
    rmse <- sqrt(mean(resid^2, na.rm = TRUE))
    mae <- mean(abs(resid), na.rm = TRUE)
    eps <- 1e-8
    mape <- mean(abs(resid) / pmax(abs(actual), eps), na.rm = TRUE) * 100
    aic <- length(resid) * log(mean(resid^2, na.rm = TRUE) + eps) + 2 * 2
  } else {
    rmse <- 0
    mae <- 0
    mape <- 0
    aic <- 0
  }

  # Прогноз: локальный линейный тренд по последнему окну
  predicted <- numeric(horizon)
  history <- ts_values
  for (h in seq_len(horizon)) {
    recent <- tail(history, window)
    x <- seq_along(recent)
    next_val <- if (length(recent) >= 2) {
      trend <- tryCatch(stats::coef(stats::lm(recent ~ x)), error = function(e) NULL)
      if (!is.null(trend) && length(trend) == 2 && !any(is.na(trend))) {
        trend[1] + trend[2] * (length(recent) + 1)
      } else {
        mean(recent)
      }
    } else {
      mean(recent)
    }
    if (is.na(next_val)) next_val <- mean(recent)
    next_val <- max(0, next_val)
    predicted[h] <- next_val
    history <- c(history, next_val)
  }

  list(
    predicted  = as.numeric(predicted),
    rmse       = rmse,
    mape       = mape,
    mae        = mae,
    aic        = aic,
    confidence = confidence
  )
}
