#!/usr/bin/env bash

###############################################################################
# Creates evoal-lang.zip with the bundled language server and evoal-lang of
#   the develop branch for evoal-benchmark-suites, whose integration tests run
#   against the snapshot of develop and need the evoal-lang of the same state.
#   The zip contains
#   - language-server/ as languages-ts:build bundles it (main.cjs,
#     evoal-lang.cjs and licenses/) with its SBOM as language-server/sbom.json,
#     the layout of a release (create-release.sh --with-language-server),
#   - LICENSE.md of EvoAl,
#   - evoal-develop.txt with the lines commit=<commit>, version=<Maven version>
#     and pipeline=<URL of the pipeline>, so that the suites can log which
#     state they test.
#   Node.js is not part of it: the suites take it from the nightly package.
#   zip stores the file modes, so the copy gets fixed ones first (folders and
#   executables 755, other files 644, whatever the umask of the job).
#   Only the branch develop (no tag) uploads the zip with the job token to the
#   generic package registry as evoal-develop/develop/evoal-lang.zip and removes
#   it afterwards. Every push to develop replaces it (the cleanup policy of the
#   registry keeps one file per name). Other refs and runs outside CI only
#   create the zip. evoal:release runs the script right after the Maven deploy,
#   so that the snapshot and evoal-lang change together.
#
# Usage: ci/upload-evoal-lang.sh (from the root of the repository)
###############################################################################

set -euo pipefail

# the same paths as in ci/create-release.sh
LANGUAGE_SERVER=src/languages-ts/language-node/out/language-server
LANGUAGE_SERVER_SBOM=src/languages-ts/language-node/out/language-server.cdx.json
PACKAGE=evoal-develop
PACKAGE_VERSION=develop
ARCHIVE=evoal-lang.zip

if [ ! -f "$LANGUAGE_SERVER/main.cjs" ] || [ ! -f "$LANGUAGE_SERVER/evoal-lang.cjs" ] || [ ! -f "$LANGUAGE_SERVER_SBOM" ]; then
  echo "The language server $LANGUAGE_SERVER/main.cjs, evoal-lang $LANGUAGE_SERVER/evoal-lang.cjs or their SBOM $LANGUAGE_SERVER_SBOM is missing: run npm run bundle in src/languages-ts first." >&2
  exit 1
fi
if [ ! -f LICENSE.md ]; then
  echo "LICENSE.md is missing: run the script from the root of the repository." >&2
  exit 1
fi

UPLOAD=false
if [ "${CI_COMMIT_BRANCH:-}" = "develop" ] && [ -z "${CI_COMMIT_TAG:-}" ]; then
  UPLOAD=true
fi

COMMIT=${CI_COMMIT_SHA:-$(git rev-parse HEAD 2>/dev/null || echo unknown)}
VERSION=${MAVEN_VERSION:-unknown}
PIPELINE=${CI_PIPELINE_URL:-none}
if [ "$UPLOAD" = "true" ]; then
  for NAME in CI_JOB_TOKEN CI_API_V4_URL CI_PROJECT_ID CI_COMMIT_SHA CI_PIPELINE_URL MAVEN_VERSION; do
    if [ -z "${!NAME:-}" ]; then
      echo "$NAME is not set, but the upload needs it." >&2
      exit 1
    fi
  done
fi

STAGING=$(mktemp -d)
trap 'rm -rf "$STAGING"' EXIT

rm -f "$ARCHIVE"
cp -r "$LANGUAGE_SERVER" "$STAGING/language-server"
cp "$LANGUAGE_SERVER_SBOM" "$STAGING/language-server/sbom.json"
cp LICENSE.md "$STAGING/LICENSE.md"
printf 'commit=%s\nversion=%s\npipeline=%s\n' "$COMMIT" "$VERSION" "$PIPELINE" > "$STAGING/evoal-develop.txt"
chmod -R u=rwX,go=rX "$STAGING"
ARCHIVE_PATH="$(pwd -P)/$ARCHIVE"
(cd "$STAGING" && zip -q -r "$ARCHIVE_PATH" language-server LICENSE.md evoal-develop.txt)
echo "Created $ARCHIVE:"
cat "$STAGING/evoal-develop.txt"

if [ "$UPLOAD" = "true" ]; then
  # the job token goes to curl through standard input, so that it does not
  #   show on the command line of the process
  printf 'JOB-TOKEN: %s\n' "$CI_JOB_TOKEN" |
    curl --fail --silent --show-error --location \
         --header @- \
         --upload-file "$ARCHIVE" \
         "${CI_API_V4_URL}/projects/${CI_PROJECT_ID}/packages/generic/$PACKAGE/$PACKAGE_VERSION/$ARCHIVE"
  echo "Uploaded $ARCHIVE to $PACKAGE/$PACKAGE_VERSION"
  rm "$ARCHIVE"
fi
