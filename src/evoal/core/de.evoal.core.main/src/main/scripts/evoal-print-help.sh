#!/usr/bin/env bash

# Prints the commands of the launcher and the functions and parameters of the installation: a wrapper of
#   bin/evoal --help. EVOAL_DEBUG becomes --jdwp, and EVOAL_VM one --jvm per word, split at spaces as before.

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname "$0")/../" >/dev/null 2>&1 ; pwd -P )
fi

if [ "$#" -ne 0 ]; then
    echo "Usage: $0"
    exit 1
fi

declare -a OPTIONS=()
[ -z "${EVOAL_DEBUG+x}" ] || OPTIONS+=( "--jdwp" )
set -f
for WORD in ${EVOAL_VM:-}; do
  OPTIONS+=( "--jvm=$WORD" )
done
set +f

exec "$EVOAL_HOME/bin/evoal" ${OPTIONS[@]+"${OPTIONS[@]}"} --help
