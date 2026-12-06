#!/usr/bin/env bash

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname "$0")/../" >/dev/null 2>&1 ; pwd -P )
fi

source "$EVOAL_HOME/bin/paths.env"

if [ "$#" -lt 4 ]; then
    echo "Usage: $0 <execution-folder> <ol-file> <output-folder> <number-of-runs> [EvoAl parameters]"
    echo "         you can specify a target file by passing the parameter"
    echo "         -Boptimisation:target-points-file=<file>"
    exit 1
fi

cd "$1" || exit 1

POSITIONAL_ARGUMENTS=( "$@" )
POSITIONAL_ARGUMENTS=( "${POSITIONAL_ARGUMENTS[@]:4}" )

declare -a LOCAL_JVM_ARGUMENTS=()

if [ ${EVOAL_VM+x} ]; then
  LOCAL_JVM_ARGUMENTS+=( "${EVOAL_VM[@]}" )
fi

if [ ${EVOAL_DEBUG+x} ]; then
  LOCAL_JVM_ARGUMENTS+=( "-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=1044" )
fi

if [ ${EVOAL_LOGGING+x} ]; then
  POSITIONAL_ARGUMENTS+=( "-Bcore:logging=$EVOAL_LOGGING" )
fi

if [ ${EVOAL_SEED+x} ]; then
  POSITIONAL_ARGUMENTS+=( "-Bcore:seed=$EVOAL_SEED" )
fi

if [ ${EVOAL_THREADS+x} ]; then
  POSITIONAL_ARGUMENTS+=( "-Bcore:evaluation-threads=$EVOAL_THREADS" )
fi

# LOCAL_JVM_ARGUMENTS stays unquoted, as in every launcher: EVOAL_VM may hold several JVM
# options in one string, e.g. the agent and the options of a coverage run.
set -x
java ${LOCAL_JVM_ARGUMENTS[@]} \
     "${EVOAL_JVM_ARGUMENTS[@]}" \
     "${POSITIONAL_ARGUMENTS[@]}" \
     -Bcore:main=heuristic-search-evaluation \
     "-Boptimisation:evaluation-output-folder=$3" \
     "-Boptimisation:evaluation-iterations=$4" \
     "-Boptimisation:optimisation-configuration-file=$2"
