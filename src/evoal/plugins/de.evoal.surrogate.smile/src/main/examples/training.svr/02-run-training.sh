#!/usr/bin/env bash

# Trains the SVR output/svr.pson on the data of 01-run-generator.sh. The goodness of fit is in
# output/svr-gof.json.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-training.sh" . training.mll
