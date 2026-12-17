#!/usr/bin/env bash

# Makes the exported folders of the Java tests again (ci/export-test-models.md): for every file
#   src/evoal/**/src/test/resources/**/exported/<case>/arguments, it runs `evoal-lang export` in the
#   Docker image node:26-bookworm and writes the models into <case>/export.
#
# The first line of `arguments` is the working folder of the tool, relative to the src/test/resources
#   folder of the module, the second line the arguments of `evoal-lang export` without --output and
#   --home, e.g. `search.ddl` or `--module de.evoal.test.first`. The working folder is /work in the
#   container, so the exported files of the folder have the sources file:/work/..., and the
#   installation is /evoal, so the files of its jars have the sources jar:file:/evoal/...
#
# Needs: Docker, the built tool (npm run build in src/languages-ts, see reference/build-and-run.md)
#   and a release in ./evoal (ci/create-release.sh) whose jars have the DL files of the tests.
#
# Usage: ci/export-test-models.sh [<case folder>...]   (all cases without arguments)

set -euo pipefail

ROOT=$( cd -- "$(dirname "$0")/.." >/dev/null 2>&1 ; pwd -P )
TOOL="src/languages-ts/language-node/out/cli/main.js"
RELEASE="$ROOT/evoal"

if [ ! -f "$ROOT/$TOOL" ]; then
  echo "export-test-models.sh: The tool $TOOL is missing: run npm run build in src/languages-ts first." >&2
  exit 2
fi

if [ ! -d "$RELEASE/modules" ]; then
  echo "export-test-models.sh: The release $RELEASE is missing: run ci/create-release.sh first." >&2
  exit 2
fi

if [ "$#" -gt 0 ]; then
  CASES=("$@")
else
  CASES=()
  while IFS= read -r file; do
    CASES+=("$(dirname "$file")")
  done < <(cd "$ROOT" && find src/evoal -path '*/src/test/resources/*' -path '*/exported/*' -name arguments \
                           -not -path '*/target/*' | sort)
fi

for CASE in "${CASES[@]}"; do
  CASE_FOLDER=$( cd -- "$ROOT/$CASE" 2>/dev/null || cd -- "$CASE" ; pwd -P )
  RESOURCES="${CASE_FOLDER%%/src/test/resources/*}/src/test/resources"
  WORK=$(sed -n 1p "$CASE_FOLDER/arguments")
  read -r -a ARGUMENTS <<< "$(sed -n 2p "$CASE_FOLDER/arguments")"

  echo "Exporting ${CASE_FOLDER#"$ROOT"/}: ${ARGUMENTS[*]}"
  if [ -d "$CASE_FOLDER/export" ]; then
    find "$CASE_FOLDER/export" -mindepth 1 -delete
  fi

  docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp \
    -v "$ROOT":/repo:ro -v "$RELEASE":/evoal:ro -v "$RESOURCES/$WORK":/work:ro -v "$CASE_FOLDER":/case \
    -w /work node:26-bookworm \
    node "/repo/$TOOL" export "${ARGUMENTS[@]}" --home /evoal --output /case/export
done
