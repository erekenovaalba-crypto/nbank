#!/usr/bin/env bash
# Полный прогон API и UI тестов на полностью готовом окружении.
#
#   ./run-tests-with-docker-compose.sh
#
# Что делает скрипт:
#   1. поднимает окружение (docker compose up -d) и ждёт, пока сервисы ответят;
#   2. собирает образ с тестами и запускает контейнер (docker run --rm);
#   3. останавливает окружение (docker compose down), даже если тесты упали.
# Код возврата скрипта = код возврата тестов.

set -uo pipefail

# ---------- Настройки ----------
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="$ROOT_DIR/infra/docker_compose/docker-compose.yml"
BROWSERS_JSON="$ROOT_DIR/infra/docker_compose/config/browsers.json"
COMPOSE_NETWORK="nbank-network"          # сеть из docker-compose.yml
IMAGE_NAME="${IMAGE_NAME:-nbank-tests}"
WAIT_TIMEOUT_SEC=180

TIMESTAMP="$(date +"%Y%m%d_%H%M")"
OUTPUT_DIR="$ROOT_DIR/test-output/$TIMESTAMP"

# Адреса сервисов, как их видит хост (для проверки готовности окружения и сообщений)
APIBASEURL_HOST="http://localhost:4111"
UIBASEURL_HOST="http://localhost:80"
SELENOID_URL_HOST="http://localhost:4444"
SELENOID_UI_URL_HOST="http://localhost:6567"

# Адреса сервисов, как их видит контейнер с тестами: он подключён к сети compose,
# поэтому ходит по именам сервисов (localhost внутри контейнера был бы самим контейнером)
APIBASEURL="http://backend:4111"
UIBASEURL="http://nginx"
SELENOID_URL="http://selenoid:4444"
SELENOID_UI_URL="http://selenoid-ui:8080"

ENV_STARTED=false
TEST_EXIT_CODE=1

log()  { echo; echo ">>> $*"; }
fail() { echo "❌ $*" >&2; exit 1; }

compose() { docker compose -f "$COMPOSE_FILE" "$@"; }

# ---------- Остановка окружения (выполняется всегда при выходе) ----------
cleanup() {
  if [[ "$ENV_STARTED" == true ]]; then
    log "Останавливаю тестовое окружение (docker compose down)"
    compose down || echo "⚠️  Не удалось остановить окружение, проверьте: docker compose ps"
  fi
}
trap cleanup EXIT
trap 'echo; echo "Прервано пользователем"; exit 130' INT TERM

# ---------- Ожидание готовности сервиса ----------
wait_for() {
  local name="$1" url="$2" waited=0
  echo -n "    Жду $name ($url) "
  until curl -s -o /dev/null --max-time 2 "$url"; do
    if (( waited >= WAIT_TIMEOUT_SEC )); then
      echo
      fail "$name не ответил за ${WAIT_TIMEOUT_SEC} с"
    fi
    echo -n "."
    sleep 3
    waited=$((waited + 3))
  done
  echo " готов"
}

# ---------- Проверки перед стартом ----------
command -v docker > /dev/null 2>&1 || fail "Docker не установлен"
docker info > /dev/null 2>&1       || fail "Docker не запущен. Откройте Docker Desktop и повторите"
command -v curl > /dev/null 2>&1   || fail "Не найден curl"

# ---------- 1. Окружение ----------
log "Шаг 1/4. Скачиваю образ браузера для UI-тестов (чтобы первый тест не ждал загрузки)"
if [[ -f "$BROWSERS_JSON" ]]; then
  for image in $(grep -o 'selenoid/vnc:chrome_[0-9.]*' "$BROWSERS_JSON" | sort -u); do
    echo "    docker pull $image"
    docker pull "$image" > /dev/null || echo "⚠️  Не удалось скачать $image, продолжаю"
  done
fi

log "Шаг 2/4. Поднимаю тестовое окружение (docker compose up -d)"
ENV_STARTED=true
compose up -d || fail "docker compose up не удался"

log "Жду готовности сервисов"
wait_for "backend"  "$APIBASEURL_HOST"
wait_for "nginx"    "$UIBASEURL_HOST"
wait_for "selenoid" "$SELENOID_URL_HOST/status"

# ---------- 2. Образ и запуск тестов ----------
log "Шаг 3/4. Собираю образ с тестами ($IMAGE_NAME)"
docker build -t "$IMAGE_NAME" "$ROOT_DIR" || fail "docker build не удался"

mkdir -p "$OUTPUT_DIR/logs" "$OUTPUT_DIR/results" "$OUTPUT_DIR/report"

log "Шаг 4/4. Запускаю все API и UI тесты в контейнере (docker run --rm)"
docker run --rm \
  --network "$COMPOSE_NETWORK" \
  -v "$OUTPUT_DIR/logs":/app/logs \
  -v "$OUTPUT_DIR/results":/app/target/surefire-reports \
  -v "$OUTPUT_DIR/report":/app/target/site \
  -e APIBASEURL="$APIBASEURL" \
  -e UIBASEURL="$UIBASEURL" \
  -e UIREMOTE="$SELENOID_URL/wd/hub" \
  -e SELENOID_URL="$SELENOID_URL" \
  -e SELENOID_UI_URL="$SELENOID_UI_URL" \
  "$IMAGE_NAME" \
  bash -c 'set -o pipefail
           mvn -B test 2>&1 | tee /app/logs/run.log
           rc=$?
           mvn -B -q -DskipTests=true surefire-report:report
           exit $rc'
TEST_EXIT_CODE=$?

# ---------- Итог ----------
if [[ $TEST_EXIT_CODE -eq 0 ]]; then
  log "✅ Все тесты прошли"
else
  log "❌ Есть упавшие тесты (код $TEST_EXIT_CODE)"
fi
echo "Лог:        $OUTPUT_DIR/logs/run.log"
echo "Результаты: $OUTPUT_DIR/results"
echo "Отчёт:      $OUTPUT_DIR/report/surefire-report.html"
echo "Selenoid UI (пока окружение было поднято): $SELENOID_UI_URL_HOST"

# cleanup() остановит окружение; код возврата = результат тестов
exit "$TEST_EXIT_CODE"
