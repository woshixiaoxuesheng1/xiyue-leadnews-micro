#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$ROOT_DIR/deploy/compose.yaml"
MODE="${1:-all}"

if [[ ! -f "$ROOT_DIR/.env" ]]; then
  echo "Missing $ROOT_DIR/.env. Copy .env.example to .env and set deployment endpoints/secrets." >&2
  exit 1
fi
if grep -q 'replace-this' "$ROOT_DIR/.env"; then
  echo "Replace the placeholder credentials in .env before deploying." >&2
  exit 1
fi

cd "$ROOT_DIR"
compose=(docker compose -f "$COMPOSE_FILE")
profile_args=()

case "$MODE" in
  all)
    profile_args=(--profile core --profile admin --profile wemedia)
    services=(user article behavior schedule search admin wemedia app-gateway admin-gateway wemedia-gateway)
    modules="xiyue-leadnews-service/xiyue-leadnews-user,xiyue-leadnews-service/xiyue-leadnews-article,xiyue-leadnews-service/xiyue-leadnews-behavior,xiyue-leadnews-service/xiyue-leadnews-schedule,xiyue-leadnews-service/xiyue-leadnews-search,xiyue-leadnews-service/xiyue-leadnews-admin,xiyue-leadnews-service/xiyue-leadnews-wemedia,xiyue-leadnews-gateway/xiyue-leadnews-APP-gateway,xiyue-leadnews-gateway/xiyue-leadnews-admin-gateway,xiyue-leadnews-gateway/xiyue-leadnews-wemedia-gateway"
    ;;
  core)
    profile_args=(--profile core)
    services=(user article behavior schedule search app-gateway)
    modules="xiyue-leadnews-service/xiyue-leadnews-user,xiyue-leadnews-service/xiyue-leadnews-article,xiyue-leadnews-service/xiyue-leadnews-behavior,xiyue-leadnews-service/xiyue-leadnews-schedule,xiyue-leadnews-service/xiyue-leadnews-search,xiyue-leadnews-gateway/xiyue-leadnews-APP-gateway"
    ;;
  search)
    profile_args=(--profile core)
    services=(search)
    modules="xiyue-leadnews-service/xiyue-leadnews-search"
    ;;
  admin)
    profile_args=(--profile admin)
    services=(admin admin-gateway)
    modules="xiyue-leadnews-service/xiyue-leadnews-admin,xiyue-leadnews-gateway/xiyue-leadnews-admin-gateway"
    ;;
  wemedia)
    profile_args=(--profile wemedia)
    services=(wemedia wemedia-gateway)
    modules="xiyue-leadnews-service/xiyue-leadnews-wemedia,xiyue-leadnews-gateway/xiyue-leadnews-wemedia-gateway"
    ;;
  *)
    echo "Usage: $0 [all|core|search|admin|wemedia]" >&2
    exit 2
    ;;
esac

if [[ "${SKIP_MAVEN:-0}" == "1" ]]; then
  echo "SKIP_MAVEN=1, skip the Maven container and use existing target/*.jar"
  for module in $(echo "$modules" | tr ',' ' '); do
    if ! compgen -G "$ROOT_DIR/$module/target/*.jar" > /dev/null; then
      echo "Missing jar under $module/target, run 'mvn -o -pl $module -am package -DskipTests' first." >&2
      exit 1
    fi
  done
else
  echo "Building Maven modules for '$MODE' (tests are skipped on the deployment VM)..."
  "${compose[@]}" run --rm --no-deps -e "APP_MODULES=$modules" maven-build
fi

echo "Building runtime images sequentially..."
for service in "${services[@]}"; do
  "${compose[@]}" "${profile_args[@]}" build "$service"
done

echo "Starting Redis (built-in, shares the leadnews network)..."
"${compose[@]}" up -d --no-build redis

echo "Starting '$MODE' services..."
"${compose[@]}" "${profile_args[@]}" up -d --no-build "${services[@]}"
"${compose[@]}" "${profile_args[@]}" ps
