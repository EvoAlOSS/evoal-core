#!/usr/bin/env bash

# Trains the nearest neighbour twice, with the derived and with the written-out resampling use
# case, and fails if the goodness of fit of both differs, see README.md.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

mkdir -p output
"$EVOAL_HOME/bin/evoal-training.sh" . derived.mll
"$EVOAL_HOME/bin/evoal-training.sh" . written-out.mll

cmp output/derived/gof.json output/written-out/gof.json
