#!/usr/bin/env bash

# Reads the best expressions of every iteration and measures them into output/measures.csv, see README.md.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

"$EVOAL_HOME/bin/evoal-pipeline.sh" . measure.generator
