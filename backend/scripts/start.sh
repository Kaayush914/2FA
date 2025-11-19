#!/usr/bin/env bash
set -euo pipefail
load_env() {
  local f="$1"
  if [[ -f "$f" ]]; then
    while IFS= read -r line; do
      if [[ "$line" =~ ^([A-Za-z_][A-Za-z0-9_]*)=(.*)$ ]]; then
        export "${BASH_REMATCH[1]}=${BASH_REMATCH[2]}"
      fi
    done < "$f"
  fi
}
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
load_env "$SCRIPT_DIR/../.env"
load_env "$SCRIPT_DIR/../.env.secrets"
exec node "$SCRIPT_DIR/../src/index.js"