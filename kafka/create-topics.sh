#!/usr/bin/env bash
#
# Creates the Kafka topics declared in <topic>.properties files, and keeps their configuration up to date.
# Development only: it runs once in the Compose development environment, with the apache/kafka image.
# Production declares its topics on its own, and only their names are guaranteed to be the same as here:
# partitions, replicas and configurations depend on the size and needs of each cluster.
#
# A declaration is a properties file named after its topic:
#   partitions          the number of partitions (required)
#   replication.factor  the number of replicas of each partition (required)
#   any other key       a topic configuration (for example, retention.ms)
#
# It can be run any number of times:
#   - A missing topic is created with its partitions, replication factor and configurations.
#   - An existing topic gets the configurations of its file; any other configuration it has is kept.
#   - An existing topic with other partitions or replication factor fails: changing them moves keys to other
#     partitions or reassigns replicas, which is never done without a deliberate decision.
#
# Environment:
#   KAFKA_BOOTSTRAP_SERVERS  the brokers to connect to (required)
#   KAFKA_COMMAND_CONFIG     a client properties file, for clusters that require TLS or SASL (optional)
#   TOPICS_DIR               the folder with the declarations, searched recursively (default /topics)
#   KAFKA_BIN                the folder with the Kafka scripts (default /opt/kafka/bin)

set -euo pipefail

bootstrap_servers="${KAFKA_BOOTSTRAP_SERVERS:?KAFKA_BOOTSTRAP_SERVERS is not set}"
topics_dir="${TOPICS_DIR:-/topics}"
kafka_bin="${KAFKA_BIN:-/opt/kafka/bin}"

connection=(--bootstrap-server "$bootstrap_servers")
if [[ -n "${KAFKA_COMMAND_CONFIG:-}" ]]; then
    connection+=(--command-config "$KAFKA_COMMAND_CONFIG")
fi

fail() {
    echo "ERROR: $*" >&2
    exit 1
}

# Prints the key=value lines of a properties file, without comments, blank lines or surrounding spaces.
properties() {
    sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//' "$1" \
        | grep -v -e '^$' -e '^#' -e '^!' \
        | sed -e 's/[[:space:]]*=[[:space:]]*/=/'
}

# Prints the value of a field (PartitionCount, ReplicationFactor) of a topic, as kafka-topics.sh describes it.
described() {
    local description="$1" field="$2"
    head -n 1 <<< "$description" | tr '\t' '\n' | sed -n "s/^${field}: //p"
}

apply() {
    local file="$1"
    local topic
    topic="$(basename "$file" .properties)"

    local partitions="" replication_factor="" configs=()
    local line key value
    while IFS= read -r line; do
        [[ "$line" == *=* ]] || fail "$file: '$line' is not a key=value line"
        key="${line%%=*}"
        value="${line#*=}"
        case "$key" in
            partitions) partitions="$value" ;;
            replication.factor) replication_factor="$value" ;;
            *) configs+=("$key=$value") ;;
        esac
    done < <(properties "$file")

    [[ "$partitions" =~ ^[1-9][0-9]*$ ]] || fail "$file: partitions must be a positive number"
    [[ "$replication_factor" =~ ^[1-9][0-9]*$ ]] || fail "$file: replication.factor must be a positive number"

    local config_arguments=()
    local config
    for config in "${configs[@]}"; do
        config_arguments+=(--config "$config")
    done

    "$kafka_bin/kafka-topics.sh" "${connection[@]}" --create --if-not-exists --topic "$topic" \
        --partitions "$partitions" --replication-factor "$replication_factor" "${config_arguments[@]}" \
        > /dev/null

    local description actual_partitions actual_replication_factor
    description="$("$kafka_bin/kafka-topics.sh" "${connection[@]}" --describe --topic "$topic")"
    actual_partitions="$(described "$description" PartitionCount)"
    actual_replication_factor="$(described "$description" ReplicationFactor)"
    [[ "$actual_partitions" == "$partitions" ]] \
        || fail "$topic: has $actual_partitions partitions, $file declares $partitions"
    [[ "$actual_replication_factor" == "$replication_factor" ]] \
        || fail "$topic: has a replication factor of $actual_replication_factor, $file declares $replication_factor"

    # Also applies the configurations to a topic that already existed, whose creation was skipped. They are
    # passed as a file: --add-config separates them with commas, which some values contain.
    if (( ${#configs[@]} > 0 )); then
        local configs_file
        configs_file="$(mktemp)"
        printf '%s\n' "${configs[@]}" > "$configs_file"
        "$kafka_bin/kafka-configs.sh" "${connection[@]}" --alter --entity-type topics --entity-name "$topic" \
            --add-config-file "$configs_file" > /dev/null
        rm -f "$configs_file"
    fi

    echo "$topic: $partitions partitions, replication factor $replication_factor, configurations: ${configs[*]:-none}"
}

[[ -d "$topics_dir" ]] || fail "$topics_dir is not a folder"

mapfile -t files < <(find "$topics_dir" -name '*.properties' -type f | sort)
(( ${#files[@]} > 0 )) || fail "$topics_dir has no topic declarations (*.properties)"

for file in "${files[@]}"; do
    apply "$file"
done
