-- Solveon PostgreSQL Initialization Script
-- Run as a PostgreSQL superuser if creating the database manually outside Docker.

DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'solveon_user') THEN
        CREATE ROLE solveon_user WITH LOGIN PASSWORD 'solveon_dev_password_change_me';
    END IF;
END
$$;

SELECT 'CREATE DATABASE solveon OWNER solveon_user'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'solveon')\gexec

GRANT ALL PRIVILEGES ON DATABASE solveon TO solveon_user;
