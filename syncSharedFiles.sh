#!/bin/bash

################################################################################
#
# syncSharedFiles.sh - Copies the common.shared Scala package to related projects
#
# Run from any directory. The source is this repository's
# app/uk/gov/hmrc/common/shared directory. Each target's common/shared directory
# is replaced with the source copy.
#
# Target repositories, expected as siblings of this repository:
#   - agent-registration-frontend
#   - agent-registration
#   - agent-risking-frontend
#   - agent-risking-backend
#
################################################################################

set -euo pipefail

RED='\033[0;31m'
GREEN='\033[0;32m'
GREY='\033[0;90m'
NC='\033[0m'

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECTS_DIR="$(dirname "$SCRIPT_DIR")"
SOURCE_DIR="$SCRIPT_DIR/app/uk/gov/hmrc/common/shared"
TARGET_REPOS=(
  "agent-registration-frontend"
  "agent-registration"
  "agent-risking-frontend"
  "agent-risking-backend"
)

if [[ ! -d "$SOURCE_DIR" ]]; then
  echo -e "${RED}Error: common.shared source directory not found at $SOURCE_DIR${NC}" >&2
  exit 1
fi

for repo in "${TARGET_REPOS[@]}"; do
  if [[ ! -d "$PROJECTS_DIR/$repo" ]]; then
    echo -e "${RED}Error: Target repository not found at $PROJECTS_DIR/$repo${NC}" >&2
    exit 1
  fi
done

for repo in "${TARGET_REPOS[@]}"; do
  DEST_DIR="$PROJECTS_DIR/$repo/app/uk/gov/hmrc/common/shared"
  echo "Syncing $repo..."
  rm -rf -- "$DEST_DIR"
  mkdir -p -- "$(dirname "$DEST_DIR")"
  cp -R -- "$SOURCE_DIR" "$DEST_DIR"
  total_files="$(find "$DEST_DIR" -type f -name '*.scala' | wc -l | tr -d ' ')"
  echo -e "${GREY}Copied $total_files Scala files to $DEST_DIR${NC}"
done

echo -e "${GREEN}All common.shared packages synchronized.${NC}"
