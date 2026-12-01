# seir_forecast.R
# Вход:
#   ts_values  — numeric vector новых случаев (исторические)
#   beta       — скорость передачи инфекции
#   gamma      — скорость выздоровления
#   alpha      — скорость перехода E -> I (инкубационный период)
#   s0         — начальное число восприимчивых (обычно население)
#   e0         — начальное число в инкубационном периоде
#   i0         — начальное число инфицированных
#   horizon    — горизонт прогноза (дней)
# Выход (list):
#   $susceptible, $exposed, $infected, $recovered — numeric[horizon]
#   $predicted  — numeric[horizon], новые случаи = прирост I
#   $r0, $rt    — базовое и текущее репродуктивное число

seir_forecast <- function(ts_values, beta, gamma, alpha,
                          s0, e0, i0, horizon) {
  suppressPackageStartupMessages({
    library(deSolve)
  })

  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  N <- s0
  if (is.na(N) || N <= 0) N <- sum(ts_values) + 1
  if (is.na(i0) || i0 <= 0) {
    i0 <- max(ts_values[max(1, length(ts_values) - 6):length(ts_values)], na.rm = TRUE)
    if (is.na(i0) || i0 <= 0) i0 <- 1
  }
  if (is.na(e0) || e0 < 0) e0 <- i0

  seir_model <- function(time, state, parameters) {
    with(as.list(c(state, parameters)), {
      dS <- -(beta * S * I) / N
      dE <- (beta * S * I) / N - alpha * E
      dI <- alpha * E - gamma * I
      dR <- gamma * I
      list(c(dS, dE, dI, dR))
    })
  }

  init <- c(S = N - e0 - i0, E = e0, I = i0, R = 0)
  init[init < 0] <- 0
  times <- seq(0, horizon, by = 1)

  out <- ode(y = init, times = times, func = seir_model,
             parms = c(beta = beta, gamma = gamma, alpha = alpha))
  out <- as.data.frame(out)
  out <- out[out$time > 0, ]

  predicted <- alpha * out$E
  predicted[predicted < 0] <- 0

  rt <- (beta / gamma) * (out$S / N)

  list(
    susceptible = as.numeric(out$S),
    exposed     = as.numeric(out$E),
    infected    = as.numeric(out$I),
    recovered   = as.numeric(out$R),
    predicted   = as.numeric(predicted),
    r0          = beta / gamma,
    rt          = as.numeric(rt)
  )
}
