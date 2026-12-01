-- ============================================================
-- Представления (views) для отчётности
-- ============================================================

-- Последние актуальные показатели по каждому региону
CREATE OR REPLACE VIEW v_region_latest_stats AS
SELECT
    r.id          AS region_id,
    r.name        AS region_name,
    f.date        AS last_date,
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

-- История прогнозов с метриками запуска
CREATE OR REPLACE VIEW v_forecast_history AS
SELECT
    fr.id,
    fr.created_at,
    fr.horizon,
    r.name        AS region_name,
    fm.model_type AS model_type,
    fm.description AS model_description,
    u.login       AS analyst_login,
    fr.rmse,
    fr.mape,
    fr.mae,
    fr.aic,
    fr.r0,
    fr.rt
FROM forecast_run fr
JOIN region r ON fr.region_id = r.id
JOIN forecast_model fm ON fr.model_id = fm.id
JOIN app_user u ON fr.user_id = u.id
ORDER BY fr.created_at DESC;

-- Уведомления (сначала новые)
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
