#!/usr/bin/env bash

# Generates bicycles into output/bicycles.csv and copies the large ones into output/large.json.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-pipeline.sh" . bicycles.generator
