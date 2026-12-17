#!/usr/bin/env bash
# Публикует локально собранный образ с тестами в Docker Hub.

set -euo pipefail

# Подхватываем переменные из .env, если файл есть
if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

IMAGE_NAME="${IMAGE_NAME:-nbank-tests}"
TAG="${TAG:-latest}"
DOCKERHUB_USERNAME="${DOCKERHUB_USERNAME:-}"
DOCKERHUB_TOKEN="${DOCKERHUB_TOKEN:-}"

if [[ -z "$DOCKERHUB_USERNAME" ]]; then
  echo "Ошибка: не задана переменная DOCKERHUB_USERNAME (логин на Docker Hub)" >&2
  exit 1
fi

if [[ -z "$DOCKERHUB_TOKEN" ]]; then
  echo "Ошибка: не задана переменная DOCKERHUB_TOKEN (Access Token из Docker Hub)" >&2
  exit 1
fi

LOCAL_IMAGE="${IMAGE_NAME}:${TAG}"
REMOTE_IMAGE="${DOCKERHUB_USERNAME}/${IMAGE_NAME}:${TAG}"

if ! docker image inspect "$LOCAL_IMAGE" > /dev/null 2>&1; then
  echo "Ошибка: локальный образ ${LOCAL_IMAGE} не найден. Сначала соберите его: docker build -t ${LOCAL_IMAGE} ." >&2
  exit 1
fi

echo "==> Логин в Docker Hub как ${DOCKERHUB_USERNAME}"
echo "$DOCKERHUB_TOKEN" | docker login --username "$DOCKERHUB_USERNAME" --password-stdin

echo "==> Тегирование: ${LOCAL_IMAGE} -> ${REMOTE_IMAGE}"
docker tag "$LOCAL_IMAGE" "$REMOTE_IMAGE"

echo "==> Публикация ${REMOTE_IMAGE}"
docker push "$REMOTE_IMAGE"

echo
echo "Готово. Образ опубликован. Скачать его можно командой:"
echo "  docker pull ${REMOTE_IMAGE}"
