#!/usr/bin/env bash

# Converts an ARFF file into the format of the extension of the output file: a wrapper of bin/evoal convert-arff
#   <input.arff> <specification.ddl> <output> --folder <execution-folder> (see evoal convert-arff --help), with the
#   EvoAl parameters (-B<key>=<value>) after --.
#   The environment variables become options: EVOAL_SEED --seed, EVOAL_LOGGING --logging, EVOAL_THREADS --threads
#   (each only if it is not empty), EVOAL_DEBUG --jdwp, and EVOAL_VM one --jvm per word, split at spaces as before
#   (an option with a space needs --jvm of bin/evoal). An EvoAl parameter that sets a key of an option, e.g.
#   -Bcore:seed with EVOAL_SEED, ends with exit code 2.

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname "$0")/../" >/dev/null 2>&1 ; pwd -P )
fi

if [ "$#" -lt 4 ]; then
    echo "Usage: $0 <execution-folder> <input.arff> <specification.ddl> <output.json|.csv|.arff> [EvoAl parameters]"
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
SPECIFICATION="$3"
OUTPUT="$4"
shift 4
exec "$EVOAL_HOME/bin/evoal" convert-arff "$INPUT" "$SPECIFICATION" "$OUTPUT" "${OPTIONS[@]}" -- ${1+"$@"}
