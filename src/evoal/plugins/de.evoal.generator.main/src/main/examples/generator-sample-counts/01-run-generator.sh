#!/usr/bin/env bash

# Samples training and test points of the Forrester function in three sizes into
# output/training-<n>.csv and output/test-<n>.csv.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-pipeline.sh" . points.generator
