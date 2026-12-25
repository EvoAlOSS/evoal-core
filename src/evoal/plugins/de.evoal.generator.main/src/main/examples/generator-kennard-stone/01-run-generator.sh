#!/usr/bin/env bash

# Splits the measurements of measurements.csv by Kennard-Stone into output/training.csv and output/test.csv.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-pipeline.sh" . measurements.generator
