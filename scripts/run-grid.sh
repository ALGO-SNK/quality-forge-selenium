#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${project_root}"

mkdir -p target/artifacts/videos
chmod a+rwx target/artifacts/videos

cleanup() {
  docker compose -f docker-compose.grid.yml down --remove-orphans
}
trap cleanup EXIT

docker compose -f docker-compose.grid.yml up -d
scripts/wait-for-grid.sh
mvn clean test \
  -DsuiteXmlFile=grid.xml \
  -Drun.mode=grid \
  -Dheadless=false \
  -Dgroups="${TEST_GROUPS:-regression}" \
  -Dthreads="${THREADS:-4}"
