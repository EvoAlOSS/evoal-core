#!/usr/bin/env bash

# Splits the events of traces.csv by their case into output/training.csv and output/test.csv at random, and into
# output/earlier.csv and output/later.csv in their order.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-pipeline.sh" . traces.generator
