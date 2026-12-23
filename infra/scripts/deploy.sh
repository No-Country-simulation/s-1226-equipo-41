#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

git pull --ff-only
# If the build fails, compose aborts and the running containers stay up
docker compose -f infra/docker-compose.prod.yml up -d --build --remove-orphans
docker image prune -f
