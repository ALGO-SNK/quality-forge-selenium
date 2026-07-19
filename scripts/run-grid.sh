#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${project_root}"

video_dir="${project_root}/artifacts/videos"
grid_logs_dir="${project_root}/artifacts/grid-logs"
mkdir -p "${video_dir}" "${grid_logs_dir}"
chmod a+rwx "${video_dir}"

cleanup() {
  docker compose -f docker-compose.grid.yml down --remove-orphans >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker compose -f docker-compose.grid.yml up -d
scripts/wait-for-grid.sh
test_status=0
mvn clean test \
  -DsuiteXmlFile=grid.xml \
  -Drun.mode=grid \
  -Dheadless=false \
  -Dgroups="${TEST_GROUPS:-regression}" \
  -Dthreads="${THREADS:-4}" || test_status=$?

docker compose -f docker-compose.grid.yml stop -t 30 chrome-video firefox-video || true
docker compose -f docker-compose.grid.yml logs --no-color > "${grid_logs_dir}/selenium-grid.log" 2>&1 || true

video_status=0
if ! find "${video_dir}" -type f -name '*.mp4' -size +0c -print -quit | grep -q .; then
  echo "No non-empty Grid video recordings were produced. See ${grid_logs_dir}/selenium-grid.log." >&2
  video_status=1
fi

docker compose -f docker-compose.grid.yml down --remove-orphans
trap - EXIT

if (( test_status != 0 )); then
  exit "${test_status}"
fi
exit "${video_status}"
