@echo off
setlocal
cd /d "%~dp0"
where docker >nul 2>&1
if errorlevel 1 (
 echo Install Docker Desktop and start Docker, or follow README.md manual setup.
 pause
 exit /b 1
)
docker compose up --build -d
if errorlevel 1 (
 echo Startup failed. Check Docker Desktop and docker compose logs.
 pause
 exit /b 1
)
echo Open http://localhost:8088 after startup finishes.
start "" http://localhost:8088
pause
