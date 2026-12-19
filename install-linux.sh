#!/usr/bin/env bash
# Installs the latest successful Entropy build from GitHub Actions into the Minecraft mods folder.
#
# Usage:   ./install-linux.sh [MODS_DIR]
# Default: MODS_DIR=$HOME/.minecraft/mods (or the MODS_DIR environment variable)
#
# Requires the GitHub CLI (`gh`), logged in with `gh auth login`. Downloading build artifacts
# needs a login, even for a public repository. Close Minecraft before running this script.
set -euo pipefail

REPO="dariusgm/entropy"
WORKFLOW="build.yml"
BRANCH="${BRANCH:-main}"
ARTIFACT="Artifacts"
MODS_DIR="${1:-${MODS_DIR:-$HOME/.minecraft/mods}}"

log() { printf '[install] %s\n' "$*"; }
die() { printf '[install] ERROR: %s\n' "$*" >&2; exit 1; }

command -v gh >/dev/null 2>&1 || die "GitHub CLI 'gh' not found. Install it from https://cli.github.com/"

log "looking for the latest successful '$WORKFLOW' run on '$BRANCH' in $REPO"
if ! run="$(gh run list -R "$REPO" --workflow "$WORKFLOW" --branch "$BRANCH" --status success --limit 1 \
	--json databaseId,headSha,createdAt,displayTitle \
	--jq '.[0] | select(. != null) | "\(.databaseId)\t\(.headSha[0:7])\t\(.createdAt)\t\(.displayTitle)"')"; then
	die "could not query GitHub. Are you logged in? Run: gh auth login"
fi
[[ -n "$run" ]] || die "no successful run found. Check https://github.com/$REPO/actions"

IFS=$'\t' read -r run_id sha created title <<<"$run"
log "run $run_id, commit $sha, $created: $title"

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

log "downloading and extracting artifact '$ARTIFACT'"
gh run download "$run_id" -R "$REPO" -n "$ARTIFACT" -D "$tmp" \
	|| die "download failed (see the message above). If it says authentication: run gh auth login"

# The artifact holds build/libs: the mod jar plus a sources jar. Take only the mod jar.
mapfile -t jars < <(find "$tmp" -maxdepth 2 -type f -name 'entropy-*.jar' \
	! -name '*-sources.jar' ! -name '*-dev.jar' ! -name '*-javadoc.jar')
if (( ${#jars[@]} != 1 )); then
	log "found ${#jars[@]} candidate jars, expected exactly one:"
	find "$tmp" -type f | sed 's/^/  /' >&2
	exit 1
fi
jar="${jars[0]}"

mkdir -p "$MODS_DIR"
shopt -s nullglob
old=("$MODS_DIR"/entropy-*.jar)
shopt -u nullglob
if (( ${#old[@]} > 0 )); then
	log "removing old version(s): ${old[*]##*/}"
	rm -f -- "${old[@]}"
fi

cp -- "$jar" "$MODS_DIR/"
log "installed $(basename "$jar") into $MODS_DIR"

shopt -s nullglob
api=("$MODS_DIR"/fabric-api-*.jar)
shopt -u nullglob
if (( ${#api[@]} == 0 )); then
	log "WARNING: no fabric-api-*.jar in $MODS_DIR. Entropy needs the Fabric API for Minecraft 26.3 (modrinth.com/mod/fabric-api)."
elif (( ${#api[@]} > 1 )); then
	log "WARNING: more than one Fabric API jar in $MODS_DIR (${api[*]##*/}). Keep only one."
fi
log "done. Start the game with the Fabric profile."
