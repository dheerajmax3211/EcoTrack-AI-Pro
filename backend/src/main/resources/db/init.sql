-- EcoTrack AI Database Initialization Script
-- Run this script using: psql -U postgres -f init.sql

-- Create the database
SELECT 'CREATE DATABASE ecotrack_db' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'ecotrack_db')\gexec

-- Connect to the new database
\c ecotrack_db;

-- Create the schema
CREATE SCHEMA IF NOT EXISTS waste_tracker;

-- Grant privileges to postgres user
GRANT USAGE ON SCHEMA waste_tracker TO postgres;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA waste_tracker TO postgres;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA waste_tracker TO postgres;

-- Set search path
ALTER ROLE postgres SET search_path TO waste_tracker, public;
