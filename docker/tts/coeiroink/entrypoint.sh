#!/bin/bash
set -eu

if [[ ! -x engine/engine || ! -d speaker_info ]]; then
    echo "Mount the extracted COEIROINK Linux CPU package with an executable engine/engine and a speaker_info directory." >&2
    exit 1
fi

./engine/engine &
engine_pid=$!

# Port publishing alone cannot reach the engine because it listens on loopback.
socat TCP4-LISTEN:50033,reuseaddr,fork TCP4:127.0.0.1:50032 &
proxy_pid=$!

stop_children() {
    kill "$engine_pid" "$proxy_pid" 2>/dev/null || true
    wait "$engine_pid" "$proxy_pid" 2>/dev/null || true
}
trap stop_children EXIT
trap "exit 143" TERM
trap "exit 130" INT
wait -n "$engine_pid" "$proxy_pid"
