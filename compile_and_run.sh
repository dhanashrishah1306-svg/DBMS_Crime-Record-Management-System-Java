#!/bin/bash
echo "============================================"
echo "  CRMS Java Backend - Build and Run"
echo "============================================"

mkdir -p out

echo "Compiling Java sources..."
javac -cp "lib/*" -d out \
  src/com/crms/db/DBConnection.java \
  src/com/crms/util/JsonUtil.java \
  src/com/crms/handlers/BaseHandler.java \
  src/com/crms/handlers/StatsHandler.java \
  src/com/crms/handlers/DashboardRecentHandler.java \
  src/com/crms/handlers/StatsByTypeHandler.java \
  src/com/crms/handlers/CrimesHandler.java \
  src/com/crms/handlers/FirHandler.java \
  src/com/crms/handlers/CriminalsHandler.java \
  src/com/crms/handlers/OfficersHandler.java \
  src/com/crms/handlers/EvidenceHandler.java \
  src/com/crms/handlers/WarrantsHandler.java \
  src/com/crms/handlers/PredictHandler.java \
  src/com/crms/handlers/HeatmapHandler.java \
  src/com/crms/handlers/LogsHandler.java \
  src/com/crms/CrmsServer.java

if [ $? -ne 0 ]; then
  echo "ERROR: Compilation failed."
  exit 1
fi

echo "Compilation successful!"
echo ""
echo "Starting CRMS Java Server on port 3000..."
echo "Open http://localhost:3000 in your browser"
echo "Press Ctrl+C to stop"
echo ""
java -cp "out:lib/*" com.crms.CrmsServer
