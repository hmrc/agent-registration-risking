#!/bin/bash

################################################################################
#
# syncSharedFilesFrom.sh - Synchronizes shared Scala packages between related projects
#
# Usage:
#   ./syncSharedFilesFrom.sh <service>
#
# Arguments:
#   service   (required) The repository containing the changes to sync. One of:
#               agent-registration
#               agent-registration-frontend
#               agent-registration-risking
#               agent-risking-backend
#               agent-risking-frontend
#
# Shared packages (a repo only syncs the packages it is a member of):
#   registration  app/uk/gov/hmrc/agentregistration/shared
#                 members: agent-registration, agent-registration-frontend,
#                          agent-registration-risking
#   risking       app/uk/gov/hmrc/agentriskingbackend/shared
#                 members: agent-risking-backend, agent-risking-frontend,
#                          agent-registration-risking
#   common        app/uk/gov/hmrc/common/shared
#                 members: all five repositories
#
# Behaviour:
#   - For every package the service is a member of, the package directory in
#     each other member repo is deleted and replaced by the service's copy
#     (only *.scala files are copied).
#   - e.g. agent-risking-frontend copies `risking` to agent-risking-backend and
#     agent-registration-risking, and `common` to all other repos. It does not
#     touch `registration`.
#   - Repositories must be siblings of this repository.
#   - Can be run from any directory. In IntelliJ, run the bash blocks in
#     readme/syncSharedFilesFrom.md.
#
# Examples:
#   ./syncSharedFilesFrom.sh agent-risking-frontend
#   ./syncSharedFilesFrom.sh agent-registration
#
################################################################################

set -euo pipefail

RED='\033[0;31m'
GREEN='\033[0;32m'
GREY='\033[0;90m'
NC='\033[0m'

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECTS_DIR="$(dirname "$SCRIPT_DIR")"

ALL_SERVICES=("agent-registration" "agent-registration-frontend" "agent-registration-risking" "agent-risking-backend" "agent-risking-frontend")

usage() {
  echo -e "${RED}Usage: $0 <service>${NC}" >&2
  echo -e "${RED}Services: ${ALL_SERVICES[*]}${NC}" >&2
  exit 1
}

fail() {
  echo -e "${RED}Error: $1${NC}" >&2
  exit 1
}

# Prints the shared path of a package, and sets PACKAGE_REPOS to its member repos
package_config() {
  case "$1" in
  registration)
    SHARED_PATH="app/uk/gov/hmrc/agentregistration/shared"
    PACKAGE_REPOS=("agent-registration" "agent-registration-frontend" "agent-registration-risking")
    ;;
  risking)
    SHARED_PATH="app/uk/gov/hmrc/agentriskingbackend/shared"
    PACKAGE_REPOS=("agent-risking-backend" "agent-risking-frontend" "agent-registration-risking")
    ;;
  common)
    SHARED_PATH="app/uk/gov/hmrc/common/shared"
    PACKAGE_REPOS=("${ALL_SERVICES[@]}")
    ;;
  esac
}

SERVICE="${1:-}"
[[ $# -eq 1 && -n "$SERVICE" ]] || usage

known=false
for s in "${ALL_SERVICES[@]}"; do
  [[ "$s" == "$SERVICE" ]] && known=true
done
$known || fail "Unknown service '$SERVICE'"

[[ -d "$PROJECTS_DIR/$SERVICE" ]] || fail "Repository not found at $PROJECTS_DIR/$SERVICE"

for package in registration risking common; do
  package_config "$package"
  is_member=false
  for repo in "${PACKAGE_REPOS[@]}"; do
    [[ "$repo" == "$SERVICE" ]] && is_member=true
  done
  $is_member || continue

  SOURCE_DIR="$PROJECTS_DIR/$SERVICE/$SHARED_PATH"
  [[ -d "$SOURCE_DIR" ]] || fail "Source directory not found at $SOURCE_DIR"

  for repo in "${PACKAGE_REPOS[@]}"; do
    [[ "$repo" != "$SERVICE" ]] || continue
    [[ -d "$PROJECTS_DIR/$repo" ]] || fail "Target repository not found at $PROJECTS_DIR/$repo"
    DEST_DIR="$PROJECTS_DIR/$repo/$SHARED_PATH"
    echo "Syncing $package: $SERVICE -> $repo..."
    rm -rf -- "$DEST_DIR"
    while IFS= read -r file; do
      dest_file="$DEST_DIR/${file#"$SOURCE_DIR"/}"
      mkdir -p -- "$(dirname "$dest_file")"
      cp -- "$file" "$dest_file"
    done < <(find "$SOURCE_DIR" -type f -name '*.scala')
    total_files="$(find "$DEST_DIR" -type f -name '*.scala' 2>/dev/null | wc -l | tr -d ' ')"
    echo -e "${GREY}Copied $total_files Scala files to $DEST_DIR${NC}"
  done
done

echo -e "${GREEN}✓ All Done${NC}"
