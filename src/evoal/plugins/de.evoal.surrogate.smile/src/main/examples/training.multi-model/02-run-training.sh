#!/usr/bin/env bash

# Trains the multi-model model/multi-model.pson (a Gaussian process for f:1, gradient boosting
# for f:2) on the data of 01-run-generator.sh; the goodness of fit is in output/gof.json.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output model
"${SHELL:-bash}" "$EVOAL_HOME/bin/evoal-training.sh" . training.mll
