@echo off
echo ============================================
echo   CRMS Java Backend - Build and Run
echo ============================================

REM Step 1: Create output folder
if not exist "out" mkdir out

REM Step 2: Compile all Java files
echo Compiling Java sources...
javac -cp "lib/*" -d out -sourcepath src ^
  src\com\crms\db\DBConnection.java ^
  src\com\crms\util\JsonUtil.java ^
  src\com\crms\handlers\BaseHandler.java ^
  src\com\crms\handlers\StatsHandler.java ^
  src\com\crms\handlers\DashboardRecentHandler.java ^
  src\com\crms\handlers\StatsByTypeHandler.java ^
  src\com\crms\handlers\CrimesHandler.java ^
  src\com\crms\handlers\FirHandler.java ^
  src\com\crms\handlers\CriminalsHandler.java ^
  src\com\crms\handlers\OfficersHandler.java ^
  src\com\crms\handlers\EvidenceHandler.java ^
  src\com\crms\handlers\WarrantsHandler.java ^
  src\com\crms\handlers\PredictHandler.java ^
  src\com\crms\handlers\HeatmapHandler.java ^
  src\com\crms\handlers\LogsHandler.java ^
  src\com\crms\CrmsServer.java

IF %ERRORLEVEL% NEQ 0 (
  echo.
  echo ERROR: Compilation failed. Check errors above.
  pause
  exit /b 1
)

echo Compilation successful!
echo.

REM Step 3: Run the server
echo Starting CRMS Java Server on port 3000...
echo Open http://localhost:3000 in your browser
echo Press Ctrl+C to stop the server
echo.
java -cp "out;lib/*" com.crms.CrmsServer

pause
