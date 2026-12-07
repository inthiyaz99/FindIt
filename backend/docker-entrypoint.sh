#!/bin/sh
set -eu

TRUSTSTORE_PATH="/etc/secrets/tidb-truststore.p12"

if [ -n "${TIDB_TRUSTSTORE_BASE64:-}" ]; then
  mkdir -p /etc/secrets
  printf '%s' "$TIDB_TRUSTSTORE_BASE64" | tr -d '[:space:]' | base64 -d > "$TRUSTSTORE_PATH"
  chmod 600 "$TRUSTSTORE_PATH"
  if [ ! -s "$TRUSTSTORE_PATH" ]; then
    echo "ERROR: Decoded TiDB truststore at $TRUSTSTORE_PATH is empty." >&2
    exit 1
  fi
fi

exec java \
  -XX:+UseContainerSupport \
  -XX:MaxRAMPercentage=75.0 \
  -Dspring.profiles.active="${SPRING_PROFILES_ACTIVE:-prod}" \
  -Dserver.port="${PORT:-8080}" \
  -jar /app/app.jar
