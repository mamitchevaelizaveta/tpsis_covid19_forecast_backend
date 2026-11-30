-- ============================================================
-- ENUM-типы для валидации значений
-- ============================================================

CREATE TYPE user_role AS ENUM ('ANALYST', 'ADMIN');
CREATE TYPE user_status AS ENUM ('ACTIVE', 'BLOCKED');
CREATE TYPE model_type AS ENUM ('SLIDING_TREND', 'ARIMA', 'SIR', 'SEIR', 'SIS');
CREATE TYPE source_type AS ENUM ('API', 'CSV', 'XLSX', 'DATABASE');
CREATE TYPE notification_type AS ENUM ('DATA_LOADED', 'FORECAST_COMPLETED', 'SYSTEM');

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
    type           source_type NOT NULL,
    path           VARCHAR(512) NOT NULL,
    last_sync_date TIMESTAMP
);

COMMENT ON TABLE data_source IS 'Внешние источники эпидемиологических данных';
COMMENT ON COLUMN data_source.path IS 'URL, путь к файлу или строка подключения';
COMMENT ON COLUMN data_source.last_sync_date IS 'Дата последней успешной синхронизации';

-- ============================================================
-- Таблица fact_data (Фактические данные)
-- ============================================================
CREATE TABLE fact_data (
    id         BIGSERIAL PRIMARY KEY,
    region_id  BIGINT NOT NULL REFERENCES region(id) ON DELETE RESTRICT,
    source_id  BIGINT NOT NULL REFERENCES data_source(id) ON DELETE RESTRICT,
    date       DATE NOT NULL,
    new_cases  INTEGER NOT NULL CHECK (new_cases >= 0),
    new_deaths INTEGER NOT NULL CHECK (new_deaths >= 0),
    CONSTRAINT uq_fact_data_region_date_source UNIQUE (region_id, date, source_id)
);

COMMENT ON TABLE fact_data IS 'Фактические показатели заболеваемости и смертности';
COMMENT ON COLUMN fact_data.date IS 'Дата фиксации данных';
COMMENT ON COLUMN fact_data.new_cases IS 'Количество новых случаев за сутки';
COMMENT ON COLUMN fact_data.new_deaths IS 'Количество новых смертей за сутки';

-- Индекс для ускорения запросов по региону и периоду
CREATE INDEX idx_fact_data_region_date ON fact_data (region_id, date);
CREATE INDEX idx_fact_data_source ON fact_data (source_id);

-- ============================================================
-- Таблица app_user (Пользователь)
-- ============================================================
CREATE TABLE app_user (
    id                BIGSERIAL PRIMARY KEY,
    login             VARCHAR(100) NOT NULL UNIQUE,
    password_hash     VARCHAR(255) NOT NULL,
    role              user_role NOT NULL,
    email             VARCHAR(255) NOT NULL,
    first_name        VARCHAR(100),
    last_name         VARCHAR(100),
    patronymic        VARCHAR(100),
    registration_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_date   TIMESTAMP,
    status            user_status NOT NULL DEFAULT 'ACTIVE'
);

COMMENT ON TABLE app_user IS 'Учётные записи пользователей системы';
COMMENT ON COLUMN app_user.password_hash IS 'Хеш пароля (BCrypt)';
COMMENT ON COLUMN app_user.role IS 'Роль пользователя: ANALYST или ADMIN';

-- Индекс для быстрого поиска по логину
CREATE INDEX idx_app_user_login ON app_user (login);
CREATE INDEX idx_app_user_role ON app_user (role);

-- ============================================================
-- Таблица forecast_model (Модель прогнозирования)
-- ============================================================
CREATE TABLE forecast_model (
    id          BIGSERIAL PRIMARY KEY,
    model_type  model_type NOT NULL UNIQUE,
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
COMMENT ON COLUMN model_parameters.target_indicator IS 'Целевой показатель (заболеваемость, смертность)';

-- Индекс по JSONB для поиска по параметрам
CREATE INDEX idx_model_parameters_gin ON model_parameters USING GIN (parameters_json);
CREATE INDEX idx_model_parameters_model ON model_parameters (model_id);

-- ============================================================
-- Таблица forecast_result (Результат прогноза)
-- ============================================================
CREATE TABLE forecast_result (
    id            BIGSERIAL PRIMARY KEY,
    model_id      BIGINT NOT NULL REFERENCES forecast_model(id) ON DELETE RESTRICT,
    region_id     BIGINT NOT NULL REFERENCES region(id) ON DELETE RESTRICT,
    user_id       BIGINT NOT NULL REFERENCES app_user(id) ON DELETE RESTRICT,
    forecast_date DATE NOT NULL,
    value         DOUBLE PRECISION NOT NULL,
    lower_bound   DOUBLE PRECISION,
    upper_bound   DOUBLE PRECISION,
    CONSTRAINT chk_forecast_bounds CHECK (lower_bound <= upper_bound)
);

-- ============================================================
-- Таблица notification (Системные уведомления)
-- ============================================================
CREATE TABLE notification (
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(255) NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    type       notification_type NOT NULL,
    is_read    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE notification IS 'Системные уведомления о загрузке данных и завершении прогнозов';
COMMENT ON COLUMN notification.is_read IS 'Флаг прочтения уведомления';
COMMENT ON COLUMN notification.created_at IS 'Дата и время создания уведомления';

-- Индекс для быстрой сортировки уведомлений по дате (сначала новые)
CREATE INDEX idx_notification_created_at ON notification (created_at DESC);

COMMENT ON TABLE forecast_result IS 'Результаты прогнозирования эпидемиологических показателей';
COMMENT ON COLUMN forecast_result.forecast_date IS 'Дата, на которую сделан прогноз';
COMMENT ON COLUMN forecast_result.value IS 'Точечное прогнозное значение';
COMMENT ON COLUMN forecast_result.lower_bound IS 'Нижняя граница доверительного интервала';
COMMENT ON COLUMN forecast_result.upper_bound IS 'Верхняя граница доверительного интервала';

-- Индексы для ускорения запросов истории прогнозов
CREATE INDEX idx_forecast_result_user ON forecast_result (user_id, forecast_date DESC);
CREATE INDEX idx_forecast_result_region_date ON forecast_result (region_id, forecast_date);
CREATE INDEX idx_forecast_result_model ON forecast_result (model_id);
