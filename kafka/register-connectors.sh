#!/usr/bin/env bash
#
# Registers the Kafka Connect connectors declared in <connector>.json files, and waits until they run.
# Development only: it runs once in the Compose development environment, with the Debezium Connect image.
# Production registers its connectors on its own (KafkaConnector resources of Strimzi).
#
# A declaration is the configuration of one connector, as the REST API of Kafka Connect receives it in
# PUT /connectors/<name>/config, in a JSON file named after the connector.
#
# It can be run any number of times:
#   - A missing connector is created, and an existing one gets the configuration of its file.
#   - Each connector must reach RUNNING, with all its tasks, before the timeout: a connector that fails, for
#     example because of a wrong password, fails the script instead of staying FAILED unnoticed.
#
# Environment:
#   KAFKA_CONNECT_URL   the REST API of Kafka Connect (required)
#   CONNECTORS_DIR      the folder with the declarations, searched recursively (default /connectors)
#   CONNECTOR_TIMEOUT   seconds to wait for each connector and its tasks to run (default 60)

set -euo pipefail

connect_url="${KAFKA_CONNECT_URL:?KAFKA_CONNECT_URL is not set}"
connectors_dir="${CONNECTORS_DIR:-/connectors}"
timeout="${CONNECTOR_TIMEOUT:-60}"

fail() {
    echo "ERROR: $*" >&2
    exit 1
}

# Prints the states in a status of the REST API: the connector first, then each of its tasks. Prints nothing
# while there is no status yet, right after the connector is created.
states() {
    { grep -o '"state":"[A-Z_]*"' <<< "$1" || true; } | sed 's/"state":"\(.*\)"/\1/'
}

register() {
    local file="$1"
    local connector
    connector="$(basename "$file" .json)"

    local response status_code
    response="$(mktemp)"
    status_code="$(curl --silent --show-error --output "$response" --write-out '%{http_code}' \
        --request PUT --header 'Content-Type: application/json' --data "@$file" \
        "$connect_url/connectors/$connector/config")"
    case "$status_code" in
        201) echo "$connector: created" ;;
        200) echo "$connector: configuration applied" ;;
        *) fail "$connector: Kafka Connect answered $status_code: $(cat "$response")" ;;
    esac
    rm -f "$response"

    local deadline=$((SECONDS + timeout))
    local status connector_state task_states
    while true; do
        status="$(curl --silent --show-error "$connect_url/connectors/$connector/status")"
        connector_state="$(states "$status" | head -n 1)"
        task_states="$(states "$status" | tail -n +2)"

        if [[ "$connector_state" == "FAILED" ]] || grep -q '^FAILED$' <<< "$task_states"; then
            fail "$connector: failed: $status"
        fi
        if [[ "$connector_state" == "RUNNING" && -n "$task_states" ]] \
            && ! grep -q -v '^RUNNING$' <<< "$task_states"; then
            echo "$connector: running, $(wc -l <<< "$task_states") task(s)"
            return
        fi
        if (( SECONDS >= deadline )); then
            fail "$connector: not running after ${timeout}s: $status"
        fi
        sleep 2
    done
}

[[ -d "$connectors_dir" ]] || fail "$connectors_dir is not a folder"

mapfile -t files < <(find "$connectors_dir" -name '*.json' -type f | sort)
(( ${#files[@]} > 0 )) || fail "$connectors_dir has no connector declarations (*.json)"

for file in "${files[@]}"; do
    register "$file"
done
