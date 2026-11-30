-- ============================================================
-- Представления (views) для аналитики
-- ============================================================

-- Представление для получения актуальной статистики по регионам
CREATE OR REPLACE VIEW v_region_latest_stats AS
SELECT
    r.name AS region_name,
    f.date AS last_date,
    f.new_cases,
    f.new_deaths
FROM region r
JOIN LATERAL (
    SELECT date, new_cases, new_deaths
    FROM fact_data fd
    WHERE fd.region_id = r.id
    ORDER BY date DESC
    LIMIT 1
) f ON TRUE;

-- Представление для истории прогнозов с информацией о модели и пользователе
CREATE OR REPLACE VIEW v_forecast_history AS
SELECT
    fr.id,
    fr.forecast_date,
    r.name AS region_name,
    fm.model_type AS model_type,
    fm.description AS model_description,
    u.login AS analyst_login,
    fr.value,
    fr.lower_bound,
    fr.upper_bound
FROM forecast_result fr
JOIN region r ON fr.region_id = r.id
JOIN forecast_model fm ON fr.model_id = fm.id
JOIN app_user u ON fr.user_id = u.id
ORDER BY fr.forecast_date DESC;

-- Представление для получения списка всех уведомлений
CREATE OR REPLACE VIEW v_notifications AS
SELECT
    id,
    title,
    message,
    type,
    is_read,
    created_at
FROM notification
ORDER BY created_at DESC;