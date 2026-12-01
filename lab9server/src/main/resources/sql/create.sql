-- ============================================================
-- Схема БД системы прогнозирования COVID-19
-- PostgreSQL 14+
-- ============================================================

-- ============================================================
-- Таблица region (Регион)
-- ============================================================
CREATE TABLE region (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL UNIQUE,
    population BIGINT NOT NULL CHECK (population > 0)
);

COMMENT ON TABLE region IS 'Административно-территориальные единицы';
COMMENT ON COLUMN region.name IS 'Название региона (уникальное)';
COMMENT ON COLUMN region.population IS 'Численность населения';

-- ============================================================
-- Таблица data_source (Источник данных)
-- ============================================================
CREATE TABLE data_source (
    id             BIGSERIAL PRIMARY KEY,
    type           VARCHAR(20) NOT NULL CHECK (type IN ('API', 'CSV', 'XLSX', 'JSON', 'DATABASE')),
    path           VARCHAR(512) NOT NULL,
    last_sync_date TIMESTAMP
);

COMMENT ON TABLE data_source IS 'Внешние источники эпидемиологических данных';
COMMENT ON COLUMN data_source.path IS 'URL, путь к файлу или строка подключения';
COMMENT ON COLUMN data_source.last_sync_date IS 'Дата последней успешной синхронизации';

-- ============================================================
-- Таблица import_metadata (Метаданные загрузки)
-- ============================================================
CREATE TABLE import_metadata (
    id            BIGSERIAL PRIMARY KEY,
    source_id     BIGINT REFERENCES data_source(id) ON DELETE SET NULL,
    source_type   VARCHAR(20) NOT NULL,
    file_name     VARCHAR(512),
    imported_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    records_count INTEGER NOT NULL DEFAULT 0,
    status        VARCHAR(20) NOT NULL CHECK (status IN ('SUCCESS', 'FAILED')),
    error_message VARCHAR(2000)
);

COMMENT ON TABLE import_metadata IS 'Метаданные загрузок эпидемиологических данных (версии наборов)';
CREATE INDEX idx_import_metadata_imported_at ON import_metadata (imported_at DESC);

-- ============================================================
-- Таблица fact_data (Фактические данные)
-- ============================================================
CREATE TABLE fact_data (
    id         BIGSERIAL PRIMARY KEY,
    region_id  BIGINT NOT NULL REFERENCES region(id) ON DELETE RESTRICT,
    source_id  BIGINT NOT NULL REFERENCES data_source(id) ON DELETE RESTRICT,
    import_id  BIGINT REFERENCES import_metadata(id) ON DELETE SET NULL,
    date       DATE NOT NULL,
    new_cases  INTEGER NOT NULL CHECK (new_cases >= 0),
    new_deaths INTEGER NOT NULL CHECK (new_deaths >= 0),
    CONSTRAINT uq_fact_data_region_date_source UNIQUE (region_id, date, source_id)
);

COMMENT ON TABLE fact_data IS 'Фактические показатели заболеваемости и смертности';
COMMENT ON COLUMN fact_data.date IS 'Дата фиксации данных';
COMMENT ON COLUMN fact_data.new_cases IS 'Количество новых случаев за сутки';
COMMENT ON COLUMN fact_data.new_deaths IS 'Количество новых смертей за сутки';

CREATE INDEX idx_fact_data_region_date ON fact_data (region_id, date);
CREATE INDEX idx_fact_data_source ON fact_data (source_id);
CREATE INDEX idx_fact_data_import ON fact_data (import_id);

-- ============================================================
-- Таблица app_user (Пользователь)
-- ============================================================
CREATE TABLE app_user (
    id                BIGSERIAL PRIMARY KEY,
    login             VARCHAR(100) NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    role              VARCHAR(20) NOT NULL CHECK (role IN ('ANALYST', 'ADMIN')),
    email             VARCHAR(255) NOT NULL,
    first_name        VARCHAR(100),
    last_name         VARCHAR(100),
    patronymic        VARCHAR(100),
    registration_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_date   TIMESTAMP,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'BLOCKED'))
);

COMMENT ON TABLE app_user IS 'Учётные записи пользователей системы';
COMMENT ON COLUMN app_user.password_hash IS 'Хеш пароля (BCrypt)';
COMMENT ON COLUMN app_user.role IS 'Роль пользователя: ANALYST или ADMIN';

CREATE INDEX idx_app_user_login ON app_user (login);
CREATE INDEX idx_app_user_role ON app_user (role);

-- ============================================================
-- Таблица audit_log (Журнал аудита)
-- ============================================================
CREATE TABLE audit_log (
    id          BIGSERIAL PRIMARY KEY,
    actor_id    BIGINT REFERENCES app_user(id) ON DELETE SET NULL,
    actor_login VARCHAR(100),
    action      VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100),
    entity_id   BIGINT,
    details     VARCHAR(2000),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE audit_log IS 'Журнал действий администраторов';
CREATE INDEX idx_audit_log_created_at ON audit_log (created_at DESC);
CREATE INDEX idx_audit_log_actor ON audit_log (actor_login);

-- ============================================================
-- Таблица forecast_model (Модель прогнозирования)
-- ============================================================
CREATE TABLE forecast_model (
    id          BIGSERIAL PRIMARY KEY,
    model_type  VARCHAR(30) NOT NULL UNIQUE
                CHECK (model_type IN ('SLIDING_TREND', 'ARIMA', 'SIR', 'SEIR', 'SIS')),
    description VARCHAR(512),
    horizon     INTEGER NOT NULL CHECK (horizon > 0 AND horizon <= 365)
);

COMMENT ON TABLE forecast_model IS 'Справочник методов прогнозирования';
COMMENT ON COLUMN forecast_model.horizon IS 'Горизонт прогнозирования (дней)';

-- ============================================================
-- Таблица model_parameters (Параметры модели)
-- ============================================================
CREATE TABLE model_parameters (
    id                BIGSERIAL PRIMARY KEY,
    model_id          BIGINT NOT NULL REFERENCES forecast_model(id) ON DELETE CASCADE,
    parameters_json   JSONB NOT NULL,
    target_indicator  VARCHAR(255)
);

COMMENT ON TABLE model_parameters IS 'Параметры конкретного запуска модели прогнозирования';
COMMENT ON COLUMN model_parameters.parameters_json IS 'Параметры модели в формате JSON (β, γ, p, d, q и т. д.)';

CREATE INDEX idx_model_parameters_gin ON model_parameters USING GIN (parameters_json);
CREATE INDEX idx_model_parameters_model ON model_parameters (model_id);

-- ============================================================
-- Таблица forecast_run (Запуск прогнозирования)
-- ============================================================
CREATE TABLE forecast_run (
    id              BIGSERIAL PRIMARY KEY,
    model_id        BIGINT NOT NULL REFERENCES forecast_model(id) ON DELETE RESTRICT,
    region_id       BIGINT NOT NULL REFERENCES region(id) ON DELETE RESTRICT,
    user_id         BIGINT NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    horizon         INTEGER NOT NULL CHECK (horizon > 0 AND horizon <= 365),
    parameters_json JSONB,
    series_json     JSONB,
    rmse            DOUBLE PRECISION,
    mape            DOUBLE PRECISION,
    mae             DOUBLE PRECISION,
    aic             DOUBLE PRECISION,
    r0              DOUBLE PRECISION,
    rt              DOUBLE PRECISION
);

COMMENT ON TABLE forecast_run IS 'Запуски прогнозирования с метриками качества';
CREATE INDEX idx_forecast_run_user ON forecast_run (user_id, created_at DESC);
CREATE INDEX idx_forecast_run_region ON forecast_run (region_id, created_at DESC);
CREATE INDEX idx_forecast_run_model ON forecast_run (model_id);

-- ============================================================
-- Таблица forecast_result (Точки прогноза)
-- ============================================================
CREATE TABLE forecast_result (
    id           BIGSERIAL PRIMARY KEY,
    run_id       BIGINT NOT NULL REFERENCES forecast_run(id) ON DELETE CASCADE,
    forecast_date DATE NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    lower_bound  DOUBLE PRECISION,
    upper_bound  DOUBLE PRECISION,
    CONSTRAINT chk_forecast_bounds CHECK (lower_bound <= upper_bound)
);

COMMENT ON TABLE forecast_result IS 'Результаты прогнозирования эпидемиологических показателей';
COMMENT ON COLUMN forecast_result.forecast_date IS 'Дата, на которую сделан прогноз';
COMMENT ON COLUMN forecast_result.value IS 'Точечное прогнозное значение';
COMMENT ON COLUMN forecast_result.lower_bound IS 'Нижняя граница доверительного интервала';
COMMENT ON COLUMN forecast_result.upper_bound IS 'Верхняя граница доверительного интервала';

CREATE INDEX idx_forecast_result_run ON forecast_result (run_id, forecast_date);

-- ============================================================
-- Таблица notification (Системные уведомления)
-- ============================================================
CREATE TABLE notification (
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(255) NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    type       VARCHAR(30) NOT NULL CHECK (type IN ('DATA_LOADED', 'FORECAST_COMPLETED', 'SYSTEM')),
    is_read    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE notification IS 'Системные уведомления о загрузке данных и завершении прогнозов';
COMMENT ON COLUMN notification.is_read IS 'Флаг прочтения уведомления';
COMMENT ON COLUMN notification.created_at IS 'Дата и время создания уведомления';

CREATE INDEX idx_notification_created_at ON notification (created_at DESC);

-- ============================================================
-- Таблица notification_settings (Настройки уведомлений)
-- ============================================================
CREATE TABLE notification_settings (
    id                        BIGSERIAL PRIMARY KEY,
    user_id                   BIGINT NOT NULL UNIQUE REFERENCES app_user(id) ON DELETE CASCADE,
    data_loaded_enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    data_stale_enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    forecast_completed_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    forecast_error_enabled    BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled            BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled             BOOLEAN NOT NULL DEFAULT FALSE,
    recipients                VARCHAR(1000),
    stale_threshold_days      INTEGER NOT NULL DEFAULT 7 CHECK (stale_threshold_days > 0),
    check_period_minutes      INTEGER NOT NULL DEFAULT 60 CHECK (check_period_minutes > 0),
    updated_at                TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE notification_settings IS 'Персональные настройки уведомлений аналитика';
