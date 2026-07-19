#!/usr/bin/env bash
set -euo pipefail

grid_url="${GRID_URL:-http://localhost:4444}"
attempts="${GRID_WAIT_ATTEMPTS:-60}"

for ((attempt = 1; attempt <= attempts; attempt++)); do
  if curl --silent --fail "${grid_url}/status" | jq --exit-status '.value.ready == true' >/dev/null; then
    echo "Selenium Grid is ready at ${grid_url}"
    exit 0
  fi
  sleep 2
done

echo "Selenium Grid did not become ready after ${attempts} attempts" >&2
exit 1
