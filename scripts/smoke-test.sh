#!/usr/bin/env bash
# Smoke test: start the dedicated test server in Docker, check that the Entropy mod loads and that
# its commands respond, then stop the server. Exits non-zero on any failure.
#
# Requires: docker with compose, a built jar (./gradlew build), docker/.env with RCON_PASSWORD.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE=(docker compose -f "$ROOT/docker/compose.yml" --env-file "$ROOT/docker/.env")
CONTAINER="entropy-mc"
STARTUP_TIMEOUT="${STARTUP_TIMEOUT:-300}"
SETTLE_SECONDS="${SETTLE_SECONDS:-10}"
LOG_FILE="$(mktemp)"
FAILED=0

log() { printf '[smoke] %s\n' "$*"; }
fail() { log "FAIL: $*"; FAILED=1; }

cleanup() {
	"${COMPOSE[@]}" stop mc >/dev/null 2>&1 || true
}
trap cleanup EXIT

if [[ ! -f "$ROOT/docker/.env" ]]; then
	log "docker/.env is missing (copy docker/.env.example and set RCON_PASSWORD)"
	exit 1
fi
if ! ls "$ROOT"/build/libs/entropy-*.jar >/dev/null 2>&1; then
	log "no jar in build/libs, run ./gradlew build first"
	exit 1
fi

log "starting server"
"${COMPOSE[@]}" up -d

log "waiting up to ${STARTUP_TIMEOUT}s for 'Done ('"
deadline=$((SECONDS + STARTUP_TIMEOUT))
until docker logs "$CONTAINER" 2>&1 | grep -q 'Done ('; do
	if (( SECONDS >= deadline )); then
		fail "server did not report 'Done (' within ${STARTUP_TIMEOUT}s"
		docker logs "$CONTAINER" >"$LOG_FILE" 2>&1 || true
		exit 1
	fi
	if [[ -z "$(docker ps -q -f "name=$CONTAINER" -f status=running)" ]]; then
		fail "container stopped before the server was ready"
		docker logs "$CONTAINER" >"$LOG_FILE" 2>&1 || true
		exit 1
	fi
	sleep 2
done
log "server ready"

rcon() { docker exec "$CONTAINER" rcon-cli "$@"; }

log "entropy status (before start)"
out="$(rcon entropy status)"
echo "$out"
grep -q 'Entropy active=false' <<<"$out" || fail "status before start did not report active=false"

log "entropy start"
out="$(rcon entropy start)"
echo "$out"
grep -q 'Entropy started' <<<"$out" || fail "start did not confirm"

log "letting the tick loop run for ${SETTLE_SECONDS}s"
sleep "$SETTLE_SECONDS"

log "entropy status (after start)"
out="$(rcon entropy status)"
echo "$out"
grep -q 'Entropy active=true' <<<"$out" || fail "status after start did not report active=true"

log "checking the log for errors"
docker logs "$CONTAINER" >"$LOG_FILE" 2>&1 || true
# Known benign first-start message: server.properties does not exist yet.
if grep -E '\[ERROR\]|Exception|Caused by' "$LOG_FILE" \
	| grep -v 'NoSuchFileException: server.properties' \
	| grep -v 'Failed to load properties from file: server.properties' \
	| grep -q .; then
	grep -E '\[ERROR\]|Exception|Caused by' "$LOG_FILE" | head -30
	fail "errors or stack traces found in the server log"
fi

log "stopping server"
rcon stop >/dev/null 2>&1 || true
deadline=$((SECONDS + 120))
until [[ -z "$(docker ps -q -f "name=$CONTAINER" -f status=running)" ]]; do
	if (( SECONDS >= deadline )); then
		fail "server did not stop within 120s"
		break
	fi
	sleep 2
done

rm -f "$LOG_FILE"
if (( FAILED )); then
	log "smoke test FAILED"
	exit 1
fi
log "smoke test passed"
