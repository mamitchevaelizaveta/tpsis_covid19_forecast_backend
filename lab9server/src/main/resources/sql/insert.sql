-- ============================================================
-- Базовые справочные данные
-- ============================================================

-- Регионы Республики Беларусь
INSERT INTO region (name, population) VALUES
    ('г. Минск', 2020000),
    ('Минская область', 1472000),
    ('Гомельская область', 1385000),
    ('Брестская область', 1348000),
    ('Витебская область', 1131000),
    ('Гродненская область', 1027000),
    ('Могилёвская область', 1005000);

-- Справочник моделей прогнозирования
INSERT INTO forecast_model (model_type, description, horizon) VALUES
    ('SLIDING_TREND', 'Скользящий тренд: усреднение по окну', 7),
    ('ARIMA', 'Модель ARIMA/SARIMA', 30),
    ('SIR', 'Компартментная модель SIR', 60),
    ('SEIR', 'Компартментная модель SEIR', 60),
    ('SIS', 'Компартментная модель SIS', 60);

-- Источники данных
INSERT INTO data_source (type, path, last_sync_date) VALUES
    ('API', 'https://api.minzdrav.gov.by/covid19/stats', CURRENT_TIMESTAMP),
    ('CSV', '/data/covid19_stats.csv', NULL),
    ('XLSX', '/data/covid19_stats.xlsx', NULL),
    ('JSON', '/data/covid19_stats.json', NULL),
    ('DATABASE', 'jdbc:postgresql://localhost:5432/project_tycho', NULL);

-- Пользователи по умолчанию создаются приложением при старте
-- (см. DefaultUsersInitializer), чтобы пароли хранились в виде корректного BCrypt-хеша.
