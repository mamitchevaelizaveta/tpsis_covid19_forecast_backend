-- ============================================================
-- Заполнение справочных данных
-- ============================================================

-- Регионы Республики Беларусь
INSERT INTO region (name, population) VALUES
    ('г. Минск', 2020000),
    ('Минская область', 1472000),
    ('Гомельская область', 1385000),
    ('Брестская область', 1348000),
    ('Витебская область', 1131000),
    ('Гродненская область', 1027000),
    ('Могилевская область', 1005000);

-- Методы прогнозирования
INSERT INTO forecast_model (model_type, description, horizon) VALUES
    ('SLIDING_TREND', 'Метод скользящих трендов', 7),
    ('ARIMA', 'Модель авторегрессии и скользящего среднего', 30),
    ('SIR', 'Компартментная модель SIR', 60),
    ('SEIR', 'Компартментная модель SEIR', 60),
    ('SIS', 'Компартментная модель SIS', 60);

-- Источники данных
INSERT INTO data_source (type, path, last_sync_date) VALUES
    ('API', 'https://api.minzdrav.gov.by/covid19/stats', CURRENT_TIMESTAMP),
    ('CSV', '/data/covid19_stats.csv', NULL),
    ('DATABASE', 'jdbc:postgresql://localhost:5432/project_tycho', NULL);

-- Тестовые пользователи (пароли захешированы BCrypt)
-- analyst / password123
-- admin / admin123
INSERT INTO app_user (login, password_hash, role, email, first_name, last_name, patronymic, status)
VALUES
    ('analyst', '$2a$10$Xk8Z3lK4Q7vN6cH2jJ9u8eYbO1aW5rT3sVfG7hM2nB4xC6zD0pL', 'ANALYST',
     'analyst@rnpcmt.by', 'Елизавета', 'Мамичева', 'Андреевна', 'ACTIVE'),
    ('admin', '$2a$10$Yl9A4mM5R8wP7dI3kK0v9fZcP2bX6sU4tWgH8iN3oC5yE7aF1qM', 'ADMIN',
     'admin@rnpcmt.by', 'Иван', 'Иванов', 'Иванович', 'ACTIVE');