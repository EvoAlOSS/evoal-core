#!/usr/bin/env bash

# Generates 256 training points (Sobol') and 100 test points (uniform) of ZDT1 with two
# variables into output/training.csv and output/test.csv.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"${SHELL:-bash}" "$EVOAL_HOME/bin/evoal-pipeline.sh" . training-data.generator
