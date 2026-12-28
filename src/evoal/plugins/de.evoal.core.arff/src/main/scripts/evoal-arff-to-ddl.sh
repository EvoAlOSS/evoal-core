#!/usr/bin/env bash

# Derives a DDL module from the attributes of an ARFF file: a wrapper of bin/evoal arff-to-ddl <input.arff>
#   <output.ddl> --folder <execution-folder> (see evoal arff-to-ddl --help), with the EvoAl parameters
#   (-B<key>=<value>) after --.
#   The environment variables become options: EVOAL_SEED --seed, EVOAL_LOGGING --logging, EVOAL_THREADS --threads
#   (each only if it is not empty), EVOAL_DEBUG --jdwp, and EVOAL_VM one --jvm per word, split at spaces as before
#   (an option with a space needs --jvm of bin/evoal). An EvoAl parameter that sets a key of an option, e.g.
#   -Bcore:seed with EVOAL_SEED, ends with exit code 2.

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname "$0")/../" >/dev/null 2>&1 ; pwd -P )
fi

if [ "$#" -lt 3 ]; then
    echo "Usage: $0 <execution-folder> <input.arff> <output.ddl> [EvoAl parameters]"
    exit 1
fi

declare -a OPTIONS=( "--folder=$1" )
[ -z "${EVOAL_SEED:-}" ] || OPTIONS+=( "--seed=$EVOAL_SEED" )
[ -z "${EVOAL_LOGGING:-}" ] || OPTIONS+=( "--logging=$EVOAL_LOGGING" )
[ -z "${EVOAL_THREADS:-}" ] || OPTIONS+=( "--threads=$EVOAL_THREADS" )
[ -z "${EVOAL_DEBUG+x}" ] || OPTIONS+=( "--jdwp" )
set -f
for WORD in ${EVOAL_VM:-}; do
  OPTIONS+=( "--jvm=$WORD" )
done
set +f

INPUT="$2"
OUTPUT="$3"
shift 3
exec "$EVOAL_HOME/bin/evoal" arff-to-ddl "$INPUT" "$OUTPUT" "${OPTIONS[@]}" -- ${1+"$@"}
