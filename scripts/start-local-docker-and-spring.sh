#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
LOCAL_SECRETS_FILE="${CLIPPER_LOCAL_SECRETS_FILE:-${PROJECT_ROOT}/.local-secrets/mysql.env}"

if [[ -f "$LOCAL_SECRETS_FILE" ]]; then
  # shellcheck source=/dev/null
  source "$LOCAL_SECRETS_FILE"
fi

LOCAL_PORT="3307"
LOCAL_DB="clipper"
LOCAL_ROOT_PASS="${MYSQL_LOCAL_ROOT_PASSWORD:-root}"
LOCAL_APP_USER="clipper"
LOCAL_APP_PASS="${MYSQL_LOCAL_APP_PASSWORD:-clipper}"
LOCAL_TZ="America/Sao_Paulo"
SPRING_PROFILE=""
DOCKER_ONLY="false"
RESET_DB="false"
MYSQL_CONTAINER="mysql-local"
MYSQL_IMAGE="mysql:8.0.41"
MYSQL_NETWORK="mysql-local_default"

usage() {
  cat <<'EOF'
Usage:
  ./scripts/start-local-docker-and-spring.sh [options] [-- maven-args]

Options:
  --local-port PORT           Local MySQL port (default: 3307)
  --local-db DATABASE         App database inside mysql-local (default: clipper)
  --local-root-pass PASSWORD  mysql-local root password (default: root)
  --local-app-user USER       App database user (default: clipper)
  --local-app-pass PASSWORD   App database password (default: clipper)
  --local-tz TZ               Container timezone (default: America/Sao_Paulo)
  --spring-profile PROFILE    Spring profile to activate
  --docker-only               Start and prepare only MySQL
  --reset-db                  Remove and recreate mysql-local with a fresh volume
  -h, --help                  Show this help

Examples:
  ./scripts/start-local-docker-and-spring.sh
  ./scripts/start-local-docker-and-spring.sh -- -DskipTests
  ./scripts/start-local-docker-and-spring.sh --docker-only
EOF
}

MVN_ARGS=()

while [[ $# -gt 0 ]]; do
  case "$1" in
    --local-port) LOCAL_PORT="$2"; shift 2 ;;
    --local-db) LOCAL_DB="$2"; shift 2 ;;
    --local-root-pass) LOCAL_ROOT_PASS="$2"; shift 2 ;;
    --local-app-user) LOCAL_APP_USER="$2"; shift 2 ;;
    --local-app-pass) LOCAL_APP_PASS="$2"; shift 2 ;;
    --local-tz) LOCAL_TZ="$2"; shift 2 ;;
    --spring-profile) SPRING_PROFILE="$2"; shift 2 ;;
    --docker-only) DOCKER_ONLY="true"; shift ;;
    --reset-db) RESET_DB="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    --) shift; MVN_ARGS=("$@"); break ;;
    *)
      echo "Invalid option: $1" >&2
      usage
      exit 1
      ;;
  esac
done

validate_token() {
  local name="$1"
  local value="$2"
  if [[ ! "$value" =~ ^[A-Za-z0-9_]+$ ]]; then
    echo "$name must contain only letters, numbers and underscore: $value" >&2
    exit 1
  fi
}

sql_string() {
  printf "%s" "$1" | sed "s/'/''/g"
}

validate_token "--local-db" "$LOCAL_DB"
validate_token "--local-app-user" "$LOCAL_APP_USER"

if ! command -v docker >/dev/null 2>&1; then
  echo "docker not found" >&2
  exit 1
fi

if ! docker info >/dev/null 2>&1; then
  echo "docker daemon is unavailable; start Docker and try again" >&2
  exit 1
fi

cd "$PROJECT_ROOT"

if [[ "$RESET_DB" == "true" ]]; then
  echo "[docker] reset ${MYSQL_CONTAINER}"
  docker rm -f "$MYSQL_CONTAINER" >/dev/null 2>&1 || true
  docker volume rm mysql-local-data >/dev/null 2>&1 || true
fi

if ! docker network inspect "$MYSQL_NETWORK" >/dev/null 2>&1; then
  echo "[docker] create network ${MYSQL_NETWORK}"
  docker network create "$MYSQL_NETWORK" >/dev/null
fi

if docker container inspect "$MYSQL_CONTAINER" >/dev/null 2>&1; then
  echo "[docker] start ${MYSQL_CONTAINER}"
  docker start "$MYSQL_CONTAINER" >/dev/null
else
  echo "[docker] create ${MYSQL_CONTAINER}"
  docker run -d \
    --name "$MYSQL_CONTAINER" \
    --network "$MYSQL_NETWORK" \
    --network-alias "$MYSQL_CONTAINER" \
    -e MYSQL_ROOT_PASSWORD="$LOCAL_ROOT_PASS" \
    -e TZ="$LOCAL_TZ" \
    -p "${LOCAL_PORT}:3306" \
    -v mysql-local-data:/var/lib/mysql \
    "$MYSQL_IMAGE" >/dev/null
fi

if ! docker inspect "$MYSQL_CONTAINER" --format '{{json .NetworkSettings.Networks}}' | grep -q "\"${MYSQL_NETWORK}\""; then
  docker network connect --alias "$MYSQL_CONTAINER" "$MYSQL_NETWORK" "$MYSQL_CONTAINER" >/dev/null 2>&1 || true
fi

echo "[docker] wait mysql"
until docker exec "$MYSQL_CONTAINER" mysqladmin ping -uroot "-p${LOCAL_ROOT_PASS}" --silent >/dev/null 2>&1; do
  sleep 2
done

APP_PASS_SQL="$(sql_string "$LOCAL_APP_PASS")"

echo "[db] ${LOCAL_DB}"
docker exec -i "$MYSQL_CONTAINER" mysql -uroot "-p${LOCAL_ROOT_PASS}" <<SQL
CREATE DATABASE IF NOT EXISTS \`${LOCAL_DB}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '${LOCAL_APP_USER}'@'%' IDENTIFIED BY '${APP_PASS_SQL}';
ALTER USER '${LOCAL_APP_USER}'@'%' IDENTIFIED BY '${APP_PASS_SQL}';
GRANT ALL PRIVILEGES ON \`${LOCAL_DB}\`.* TO '${LOCAL_APP_USER}'@'%';
FLUSH PRIVILEGES;
SQL

MYSQL_DOCKER_URL="jdbc:mysql://127.0.0.1:${LOCAL_PORT}/${LOCAL_DB}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
LOCAL_STORAGE_ROOT="${PROJECT_ROOT}/tmp"
mkdir -p "$LOCAL_STORAGE_ROOT"

export DB_HOST="127.0.0.1"
export DB_PORT="$LOCAL_PORT"
export DB_NAME="$LOCAL_DB"
export DB_USER="$LOCAL_APP_USER"
export DB_PASSWORD="$LOCAL_APP_PASS"
export DB_URL="$MYSQL_DOCKER_URL"
export DB_USERNAME="$LOCAL_APP_USER"
export MYSQL_URL="$MYSQL_DOCKER_URL"
export MYSQL_USER="$LOCAL_APP_USER"
export MYSQL_PASSWORD="$LOCAL_APP_PASS"
export MYSQL_PASS="$LOCAL_APP_PASS"
export CLIPPER_STORAGE_ROOT="$LOCAL_STORAGE_ROOT"
export SPRING_PROFILES_ACTIVE="$SPRING_PROFILE"

if [[ "$DOCKER_ONLY" == "true" ]]; then
  echo "[ok] docker ready"
  exit 0
fi

if [[ ! -f "${PROJECT_ROOT}/pom.xml" ]]; then
  echo "pom.xml not found at ${PROJECT_ROOT}" >&2
  exit 1
fi

if [[ -x "./mvnw" ]]; then
  MVN_CMD=("./mvnw")
elif command -v mvn >/dev/null 2>&1; then
  MVN_CMD=("mvn")
else
  echo "maven not found" >&2
  exit 1
fi

SPRING_RUN_ARGS=("-Dspring-boot.plugin.skip=false")
if [[ -n "$SPRING_PROFILE" ]]; then
  SPRING_RUN_ARGS+=("-Dspring-boot.run.profiles=${SPRING_PROFILE}")
fi

echo "[spring] db=${LOCAL_DB} port=${LOCAL_PORT} storage=${CLIPPER_STORAGE_ROOT}"
exec "${MVN_CMD[@]}" "${SPRING_RUN_ARGS[@]}" spring-boot:run "${MVN_ARGS[@]}"
