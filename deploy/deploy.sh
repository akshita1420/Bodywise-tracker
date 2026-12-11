#!/usr/bin/env bash
# Deploys Bodywise without heavy builds on the server.
#   deploy/deploy.sh             backend only (jar built here, uploaded, small image rebuilt on the server)
#   deploy/deploy.sh --frontend  also rebuilds the frontend on the server (memory-capped)
# Push your commits first: the server pulls from GitHub.
set -euo pipefail
HOST="${DEPLOY_HOST:-root@vps.aravindc.dev}"
DIR=/opt/bodywise
cd "$(dirname "$0")/.."

services="backend"
[ "${1:-}" = "--frontend" ] && services="backend frontend"

echo "building backend jar here..."
(cd backend && ./mvnw -q -B -DskipTests package)
jar=$(ls backend/target/*.jar | grep -v plain | head -1)

echo "uploading $(basename "$jar")..."
ssh "$HOST" "cd $DIR && git pull -q"
scp -q "$jar" "$HOST:$DIR/backend/app.jar"

echo "restarting: $services"
ssh "$HOST" "cd $DIR \
  && grep -q '^BACKEND_DOCKERFILE=' .env || echo 'BACKEND_DOCKERFILE=Dockerfile.prebuilt' >> .env; \
  cd $DIR && docker compose -p bodywise up -d --build $services \
  && docker image prune -f >/dev/null \
  && docker builder prune -f --filter until=24h >/dev/null \
  && docker compose -p bodywise ps --format '{{.Name}} {{.Status}}'"
