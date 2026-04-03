@echo off
echo Setting up EcoTrack AI Database...
echo.

set PGPASSWORD=admin123

echo Creating database...
"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U postgres -c "SELECT 'CREATE DATABASE ecotrack_db' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'ecotrack_db');" 2>&1
echo.

echo Creating schema...
"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U postgres -d ecotrack_db -c "CREATE SCHEMA IF NOT EXISTS waste_tracker;" 2>&1
echo.

echo Database setup complete!
echo.
echo Database: ecotrack_db
echo Schema: waste_tracker
echo User: postgres
echo Password: password
pause
