#!/usr/bin/env bash

# Runs the search of 01-run-search.sh again with an evaluation budget of 150 instead of 310. An override on the
# command line changes the budget, search.ol stays as it is, see README.md.

set -e

export EVOAL_HOME=${EVOAL_HOME:-$( cd -- "$(dirname "$0")/../../" >/dev/null 2>&1 ; pwd -P )}
export EVOAL_LOGGING=${EVOAL_LOGGING:-INFO}

"$EVOAL_HOME/bin/evoal-search.sh" . search.ol output/with-override \
    "-Bcore:override=/algorithm/'stopping-criteria'[evaluation-budget]/'maximum-evaluations' := 150"
