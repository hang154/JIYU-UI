#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d build/watch.XXXXXX)
trap 'rm -f "$tmp/started"; rmdir "$tmp"' EXIT
./watch bash -c 'if [[ ! -e $1 ]]; then touch "$1"; kill -9 $$; fi; echo PASS restart' _ "$tmp/started"
rm "$tmp/started"
COOLDOWN=1 ./watch bash -c 'if [[ ! -e $1 ]]; then touch "$1"; exit 75; fi; echo PASS cooldown' _ "$tmp/started"
