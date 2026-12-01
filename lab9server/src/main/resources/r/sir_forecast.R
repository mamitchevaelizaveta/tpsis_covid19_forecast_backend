# sir_forecast.R
# Вход:
#   ts_values          — numeric vector новых случаев (исторические)
#   beta, gamma        — параметры SIR
#   initial_susceptible— начальное число восприимчивых (обычно население)
#   horizon            — горизонт прогноза (дней)
# Выход (list):
#   $susceptible — numeric[horizon]
#   $infected    — numeric[horizon]
#   $recovered   — numeric[horizon]
#   $predicted   — numeric[horizon], новые случаи = dI/dt (или I на день)
#   $r0          — beta / gamma
#   $rt          — numeric[horizon], текущее репродуктивное число (упрощённо)
#   $peak_infected, $peak_day

sir_forecast <- function(ts_values, beta, gamma, initial_susceptible, horizon) {
  suppressPackageStartupMessages({
    library(deSolve)
  })

  ts_values <- as.numeric(ts_values)
  ts_values[is.na(ts_values)] <- 0

  # Начальное число инфицированных — последнее наблюдение (или сумма последних 7 дней)
  n <- length(ts_values)
  if (n == 0) stop("SIR: пустой временной ряд")
  initial_infected <- max(ts_values[max(1, n - 6):n], na.rm = TRUE)
  if (initial_infected <= 0) initial_infected <- 1

  N <- initial_susceptible

  # ODE-система SIR
  sir_model <- function(time, state, parameters) {
    with(as.list(c(state, parameters)), {
      dS <- - (beta * I * S) / N
      dI <- (beta * I * S) / N - gamma * I
      dR <- gamma * I
      list(c(dS, dI, dR))
    })
  }

  # Начальное состояние: восприимчивые = N - I0, инфицированные = I0, выздоровевшие = 0
  init <- c(S = N - initial_infected, I = initial_infected, R = 0)
  times <- seq(0, horizon, by = 1)

  out <- ode(y = init, times = times, func = sir_model, parms = c(beta = beta, gamma = gamma))
  out <- as.data.frame(out)

  # Убираем t=0 — прогноз начиная с t=1
  out <- out[out$time > 0, ]
  predicted <- beta * out$I * out$S / N
  predicted[predicted < 0] <- 0

  # Rt = beta/gamma * S/N (упрощённо)
  rt <- (beta / gamma) * (out$S / N)

  # Пик инфицированных
  peak_idx <- which.max(out$I)
  peak_infected <- out$I[peak_idx]
  peak_day <- out$time[peak_idx]

  list(
    susceptible   = as.numeric(out$S),
    infected      = as.numeric(out$I),
    recovered     = as.numeric(out$R),
    predicted     = as.numeric(predicted),
    r0            = beta / gamma,
    rt            = as.numeric(rt),
    peak_infected = peak_infected,
    peak_day      = peak_day
  )
}