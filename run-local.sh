#!/usr/bin/env bash
# Build the React page into the jar, then run the app against local Postgres (database "roti").
# Open http://localhost:8090 after it starts.
set -euo pipefail
cd "$(dirname "$0")"

# Reuse the portable JDK from the Tomato project folder if JAVA_HOME is not set.
if [ -z "${JAVA_HOME:-}" ]; then
  JAVA_HOME="$(ls -d "$PWD/../ACCIO JOB/.tools/jdk/"*/ | head -1)"
  export JAVA_HOME
fi

(cd frontend && npm install --no-audit --no-fund && npm run build)
(cd backend && mvn -B -q -DskipTests package)

export PORT="${PORT:-8090}"
exec "$JAVA_HOME/bin/java" -Xmx300m -jar backend/target/roti-ledger.jar
