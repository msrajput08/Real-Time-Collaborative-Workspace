-- Optional manual database initialization for local development.
-- Create the dedicated workspace user separately with a unique password.
CREATE DATABASE IF NOT EXISTS workspace CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
-- The app's Hibernate entity mappings initialize tables on first startup.
-- Never use the disposable integration-test database for production data.
