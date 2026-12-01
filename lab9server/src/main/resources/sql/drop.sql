-- ============================================================
-- Удаление объектов схемы (порядок важен из-за внешних ключей)
-- ============================================================

DROP VIEW IF EXISTS v_notifications CASCADE;
DROP VIEW IF EXISTS v_forecast_history CASCADE;
DROP VIEW IF EXISTS v_region_latest_stats CASCADE;

DROP TABLE IF EXISTS notification_settings CASCADE;
DROP TABLE IF EXISTS notification CASCADE;
DROP TABLE IF EXISTS forecast_result CASCADE;
DROP TABLE IF EXISTS forecast_run CASCADE;
DROP TABLE IF EXISTS model_parameters CASCADE;
DROP TABLE IF EXISTS forecast_model CASCADE;
DROP TABLE IF EXISTS audit_log CASCADE;
DROP TABLE IF EXISTS fact_data CASCADE;
DROP TABLE IF EXISTS import_metadata CASCADE;
DROP TABLE IF EXISTS data_source CASCADE;
DROP TABLE IF EXISTS app_user CASCADE;
DROP TABLE IF EXISTS region CASCADE;

-- Удаление устаревших ENUM-типов (совместимость со старой схемой)
DROP TYPE IF EXISTS user_role CASCADE;
DROP TYPE IF EXISTS user_status CASCADE;
DROP TYPE IF EXISTS model_type CASCADE;
DROP TYPE IF EXISTS source_type CASCADE;
DROP TYPE IF EXISTS notification_type CASCADE;
