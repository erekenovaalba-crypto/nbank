#!/usr/bin/env bash
# Замеры времени прогона всех API и UI тестов при разном числе потоков.
#
#   ./measure-parallel.sh              # конфигурации по умолчанию: 1 2 3 5 8 потоков (1 = без параллелизации)
#   ./measure-parallel.sh 1 5          # только указанные конфигурации
#
# Для КАЖДОЙ конфигурации скрипт заново поднимает окружение (чистая база, честное сравнение),
# запускает все тесты в контейнере и снимает три времени:
#   - время старта приложения: docker compose up -d + ожидание готовности сервисов;
#   - чистое время прогона тестов: от первого до последнего теста (считает TimingExtension);
#   - общее время: старт приложения + весь docker run (Maven, тесты, отчёт).
# Итоговая таблица сохраняется в test-output/measure-<дата>/measure-report.md.

set -uo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
COMPOSE_FILE="$ROOT_DIR/infra/docker_compose/docker-compose.yml"
BROWSERS_JSON="$ROOT_DIR/infra/docker_compose/config/browsers.json"
COMPOSE_NETWORK="nbank-network"
IMAGE_NAME="${IMAGE_NAME:-nbank-tests}"
WAIT_TIMEOUT_SEC=180
CONFIGS=("$@")
[[ ${#CONFIGS[@]} -eq 0 ]] && CONFIGS=(1 2 3 5 8)

OUT_DIR="$ROOT_DIR/test-output/measure-$(date +"%Y%m%d_%H%M%S")"
REPORT="$OUT_DIR/measure-report.md"
ENV_STARTED=false

log()  { echo; echo ">>> $*"; }
fail() { echo "❌ $*" >&2; exit 1; }
compose() { docker compose -f "$COMPOSE_FILE" "$@"; }

# Защита от двух одновременных запусков: они используют одно и то же окружение (одни порты и имена контейнеров)
LOCK_DIR="${TMPDIR:-/tmp}/nbank-env.lock"
LOCK_ACQUIRED=false
acquire_lock() {
  if mkdir "$LOCK_DIR" 2>/dev/null; then
    echo $$ > "$LOCK_DIR/pid"; LOCK_ACQUIRED=true; return
  fi
  local old_pid
  old_pid=$(cat "$LOCK_DIR/pid" 2>/dev/null)
  if [[ -n "$old_pid" ]] && kill -0 "$old_pid" 2>/dev/null; then
    fail "Другой прогон уже запущен (PID $old_pid). Дождитесь его окончания или остановите его (Ctrl+C в его терминале)"
  fi
  rm -rf "$LOCK_DIR"; mkdir "$LOCK_DIR" && echo $$ > "$LOCK_DIR/pid"; LOCK_ACQUIRED=true
}
release_lock() { [[ "$LOCK_ACQUIRED" == true ]] && rm -rf "$LOCK_DIR"; }

cleanup() {
  release_lock
  if [[ "$ENV_STARTED" == true ]]; then
    log "Останавливаю окружение"
    compose down > /dev/null 2>&1 || echo "⚠️  Не удалось остановить окружение: docker compose ps"
  fi
}
trap cleanup EXIT
trap 'echo; echo "Прервано пользователем"; exit 130' INT TERM

wait_for() {
  local name="$1" url="$2" waited=0
  until curl -s -o /dev/null --max-time 2 "$url"; do
    (( waited >= WAIT_TIMEOUT_SEC )) && fail "$name не ответил за ${WAIT_TIMEOUT_SEC} с"
    sleep 2
    waited=$((waited + 2))
  done
}

# значение ключа из файла с итогами, который пишет TimingExtension
summary_value() { grep "^$2=" "$1" 2>/dev/null | cut -d= -f2; }

acquire_lock
command -v docker > /dev/null 2>&1 || fail "Docker не установлен"
docker info > /dev/null 2>&1       || fail "Docker не запущен. Откройте Docker Desktop и повторите"
command -v curl > /dev/null 2>&1   || fail "Не найден curl"
mkdir -p "$OUT_DIR"

log "Скачиваю образ браузера и собираю образ с тестами"
if [[ -f "$BROWSERS_JSON" ]]; then
  for image in $(grep -o 'selenoid/vnc:chrome_[0-9.]*' "$BROWSERS_JSON" | sort -u); do
    docker pull "$image" > /dev/null || echo "⚠️  Не удалось скачать $image"
  done
fi
docker build -t "$IMAGE_NAME" "$ROOT_DIR" > "$OUT_DIR/docker-build.log" 2>&1 || fail "docker build не удался, см. $OUT_DIR/docker-build.log"

{
  echo "# Замеры времени прогона тестов"
  echo
  echo "| Конфигурация | Кол-во тредов | Время старта приложения | Время чистого прогона тестов | Общее время выполнения | Тестов | Упало | Ускорение |"
  echo "|---|---|---|---|---|---|---|---|"
} > "$REPORT"

BASE_CLEAN=""
for threads in "${CONFIGS[@]}"; do
  label="threads-$threads"
  run_dir="$OUT_DIR/$label"
  mkdir -p "$run_dir/results"

  if [[ "$threads" -le 1 ]]; then
    config_name="Без параллелизации"
    parallel_args=(-Djunit.jupiter.execution.parallel.enabled=false)
  else
    config_name="С параллелизацией"
    parallel_args=(-Djunit.jupiter.execution.parallel.enabled=true
                   -Djunit.jupiter.execution.parallel.config.fixed.parallelism="$threads"
                   -Djunit.jupiter.execution.parallel.config.fixed.max-pool-size="$threads")
  fi

  log "=== Конфигурация: $config_name, потоков: $threads ==="

  # --- старт приложения (с чистой базой) ---
  compose down > /dev/null 2>&1
  start_ts=$(date +%s)
  ENV_STARTED=true
  compose up -d > "$run_dir/compose-up.log" 2>&1 || fail "docker compose up не удался, см. $run_dir/compose-up.log"
  wait_for "backend"  "http://localhost:4111"
  wait_for "nginx"    "http://localhost:80"
  wait_for "selenoid" "http://localhost:4444/status"
  app_start=$(( $(date +%s) - start_ts ))
  echo "Окружение готово за ${app_start} с"

  # --- прогон тестов ---
  run_ts=$(date +%s)
  docker run --rm \
    --network "$COMPOSE_NETWORK" \
    -v "$run_dir/results":/app/target/surefire-reports \
    -e APIBASEURL="http://backend:4111" \
    -e UIBASEURL="http://nginx" \
    -e UIREMOTE="http://selenoid:4444/wd/hub" \
    "$IMAGE_NAME" \
    mvn -B test "${parallel_args[@]}" -Dtiming.label="$label" -Dtiming.dir=/app/target/surefire-reports \
    > "$run_dir/run.log" 2>&1
  test_exit=$?
  run_total=$(( $(date +%s) - run_ts ))
  total=$(( app_start + run_total ))

  summary="$run_dir/results/timing-summary-$label.properties"
  clean=$(summary_value "$summary" wallSeconds);  clean=${clean:-"нет данных"}
  tests=$(summary_value "$summary" tests);        tests=${tests:-"-"}
  failed=$(summary_value "$summary" failed);      failed=${failed:-"-"}

  if [[ -z "$BASE_CLEAN" && "$clean" != "нет данных" ]]; then BASE_CLEAN="$clean"; fi
  speedup="-"
  if [[ -n "$BASE_CLEAN" && "$clean" != "нет данных" ]]; then
    speedup=$(awk -v base="$BASE_CLEAN" -v cur="$clean" 'BEGIN { if (cur > 0) printf "x%.2f", base / cur; else print "-" }')
  fi

  echo "| $config_name | $threads | ${app_start} с | ${clean} с | ${total} с | $tests | $failed | $speedup |" >> "$REPORT"
  echo "Тесты завершились с кодом $test_exit. Чистое время: ${clean} с, общее: ${total} с, упало: $failed"

  compose down > /dev/null 2>&1
  ENV_STARTED=false
done

log "Готово. Итоговая таблица:"
echo
cat "$REPORT"
echo
echo "Файл с таблицей: $REPORT"
echo "Логи и замеры по каждому тесту: $OUT_DIR/threads-*/"
