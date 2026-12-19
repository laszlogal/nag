#!/usr/bin/env bash
set -euo pipefail

readonly SCRIPT_DIRECTORY="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

export CI_PREVIEW=1
exec "$SCRIPT_DIRECTORY/fresh-build.sh"
