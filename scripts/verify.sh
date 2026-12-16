#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
./mvnw -o -ntp -q test
cd frontend
npm run lint
npx --yes tsc --noEmit
npm test
npm run build
