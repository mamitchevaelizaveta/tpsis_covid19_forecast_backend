# sis_forecast.R
# Вход:
#   ts_values  — numeric vector новых случаев (исторические)
#   beta       — скорость передачи инфекции
#   gamma      — скорость выздоровления (возврат в восприимчивые)
#   s0         — начальное число восприимчивых (обычно население)
#   horizon    — горизонт прогноза (дней)
# Выход (list):
#   $susceptible, $infected — numeric[horizon]
#   $predicted — numeric[horizon], новые случаи = прирост I
#   $r0, $rt   — базовое и текущее репродуктивное число

sis_forecast <- function(ts_values, beta, gamma, s0, horizon) {
  suppressPackageStartupMessages({
    library(deSolve)
  })

  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  N <- s0
  if (is.na(N) || N <= 0) N <- sum(ts_values) + 1

  n <- length(ts_values)
  if (n == 0) stop("SIS: пустой временной ряд")
  initial_infected <- max(ts_values[max(1, n - 6):n], na.rm = TRUE)
  if (is.na(initial_infected) || initial_infected <= 0) initial_infected <- 1
  if (initial_infected > N) initial_infected <- N

  sis_model <- function(time, state, parameters) {
    with(as.list(c(state, parameters)), {
      dS <- -(beta * S * I) / N + gamma * I
      dI <- (beta * S * I) / N - gamma * I
      list(c(dS, dI))
    })
  }

  init <- c(S = N - initial_infected, I = initial_infected)
  times <- seq(0, horizon, by = 1)

  out <- ode(y = init, times = times, func = sis_model,
             parms = c(beta = beta, gamma = gamma))
  out <- as.data.frame(out)
  out <- out[out$time > 0, ]

  predicted <- beta * out$S * out$I / N
  predicted[predicted < 0] <- 0

  rt <- (beta / gamma) * (out$S / N)

  list(
    susceptible = as.numeric(out$S),
    infected    = as.numeric(out$I),
    predicted   = as.numeric(predicted),
    r0          = beta / gamma,
    rt          = as.numeric(rt)
  )
}
