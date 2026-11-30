-- ============================================================
-- Скрипт генерации базы данных
-- Система прогнозирования эпидемиологических показателей
-- СУБД: PostgreSQL 14+
-- ============================================================

-- Удаление существующих таблиц (если есть) в обратном порядке
DROP TABLE IF EXISTS forecast_result CASCADE;
DROP TABLE IF EXISTS model_parameters CASCADE;
DROP TABLE IF EXISTS forecast_model CASCADE;
DROP TABLE IF EXISTS fact_data CASCADE;
DROP TABLE IF EXISTS data_source CASCADE;
DROP TABLE IF EXISTS region CASCADE;
DROP TABLE IF EXISTS notification CASCADE;
DROP TABLE IF EXISTS app_user CASCADE;
DROP TYPE IF EXISTS user_role CASCADE;
DROP TYPE IF EXISTS user_status CASCADE;
DROP TYPE IF EXISTS model_type CASCADE;
DROP TYPE IF EXISTS source_type CASCADE;
DROP TYPE IF EXISTS notification_type CASCADE;