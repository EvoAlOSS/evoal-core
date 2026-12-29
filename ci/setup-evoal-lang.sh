#!/usr/bin/env bash
#
# Fills a folder with the Node.js (node/) and the evoal-lang (language-server/evoal-lang.cjs) that the
#   unit tests of EvoAl and of its plugins need, and prints the absolute path of the folder, and only
#   that, on standard output. Messages go to standard error. The tests read their DSL files through
#   evoal-lang (LanguageHelper of core.junit), which they start with the Node.js of the folder that the
#   environment variable EVOAL_LANG_HOME names. A run outside an installation, e.g. a launch from an
#   IDE, uses the folder as well.
#
# The folder gets
#   - node/: the Node.js of the platform that ci/node/SHASUMS256.txt pins, downloaded from
#     nodejs.org and checked against the checksums by ci/download-node.sh (node/bin/node, node.exe on
#     Windows, and node/LICENSE),
#   - language-server/: evoal-lang and the language server
#       - by default from the zip evoal-develop/develop/evoal-lang.zip of evoal-core's generic package
#         registry, which evoal:release uploads on every push to develop (ci/upload-evoal-lang.sh). The
#         script logs the commit, the version and the pipeline of its evoal-develop.txt and keeps the
#         file in the folder.
#       - with --build from src/languages-ts of this repository, built in Docker (node:26-bookworm,
#         npm ci, npm run build and npm run bundle as the current user). The script logs the commit of
#         the repository and whether src/languages-ts, the .ecore files of the languages or the JSON
#         schemas of the memory model have uncommitted changes. Use it after a change of the languages, whose tests need the new
#         evoal-lang. The npm packages of the container, some with binaries for Linux, go into Docker
#         volumes that end with it, so the node_modules/ of src/languages-ts on the machine stay as they
#         are. The build still writes its output (out/ and the generated files) to src/languages-ts.
#
# Nothing is installed on the machine: Node.js runs only from the folder, and npm only in Docker. The
#   script logs the version of the Node.js (node --version) and goes on if it does not run.
#
# The platform is this machine's, from uname as in ci/create-release.sh: linux-x86_64, linux-arm64,
#   macosx-arm64, macosx-x86_64 or windows-x86_64 (Git Bash, MSYS2 or Cygwin). --platform names another
#   one of them, for a folder that a container uses, e.g. linux-x86_64 for ci/regressions-in-docker.sh. The
#   script then does not start the Node.js and logs no version.
#
# The download of the zip authenticates with the job token in CI (CI_JOB_TOKEN) and outside CI with
#   GITLAB_TOKEN if it is set (a personal access token with the scope read_api). curl reads the header
#   from standard input, so that the token does not show on the command line. Only the first request
#   sends it: a redirect (to object storage, for instance) is fetched with a second request without a
#   token. The script replaces node/, language-server/ and evoal-develop.txt in the folder and leaves the
#   rest of it as it is. ci/setup-evoal-lang-test.sh tests it.
#
# Needs bash, curl and unzip, with --build also Docker and git.
#
# Usage: export EVOAL_LANG_HOME=$(ci/setup-evoal-lang.sh [--build] [--platform <platform>] <folder>)
#
set -euo pipefail

USAGE="Usage: $0 [--build] [--platform <platform>] <folder>"
PLATFORMS="linux-x86_64 linux-arm64 macosx-arm64 macosx-x86_64 windows-x86_64"
BUILD=false
PLATFORM=""
while [ $# -gt 0 ]; do
    case "$1" in
        --build)
            BUILD=true
            shift
            ;;
        --platform)
            if [ $# -lt 2 ]; then
                echo "$USAGE" >&2
                exit 1
            fi
            PLATFORM="$2"
            shift 2
            ;;
        *)
            break
            ;;
    esac
done
if [ $# -ne 1 ] || [ -z "$1" ]; then
    echo "$USAGE" >&2
    exit 1
fi
if [ -n "$PLATFORM" ] && [[ " $PLATFORMS " != *" $PLATFORM "* ]]; then
    echo "There is no Node.js of EvoAl for the platform $PLATFORM, only for $PLATFORMS" >&2
    exit 1
fi

TOOLS="curl unzip"
if [ "$BUILD" = true ]; then
    TOOLS="curl docker git"
fi
for TOOL in $TOOLS; do
    if ! command -v "$TOOL" > /dev/null 2>&1; then
        echo "$0 needs $TOOL, which is not installed" >&2
        exit 1
    fi
done

# the platform of this machine, empty if EvoAl has no Node.js for it
case "$(uname -s)-$(uname -m)" in
    Linux-x86_64) HOST_PLATFORM=linux-x86_64 ;;
    Linux-aarch64|Linux-arm64) HOST_PLATFORM=linux-arm64 ;;
    Darwin-arm64) HOST_PLATFORM=macosx-arm64 ;;
    Darwin-x86_64) HOST_PLATFORM=macosx-x86_64 ;;
    MINGW*-x86_64|MSYS*-x86_64|CYGWIN*-x86_64) HOST_PLATFORM=windows-x86_64 ;;
    *) HOST_PLATFORM="" ;;
esac
if [ -z "$PLATFORM" ]; then
    if [ -z "$HOST_PLATFORM" ]; then
        echo "There is no Node.js of EvoAl for $(uname -s) on $(uname -m)" >&2
        exit 1
    fi
    PLATFORM="$HOST_PLATFORM"
fi

HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/.." && pwd)
# the API of evoal-core (project 30380)
EVOAL_CORE_API="${CI_API_V4_URL:-https://gitlab.informatik.uni-bremen.de/api/v4}/projects/30380"
ZIP_URL="$EVOAL_CORE_API/packages/generic/evoal-develop/develop/evoal-lang.zip"

mkdir -p "$1"
FOLDER=$(cd "$1" && pwd)

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

# Downloads the URL into the file. Fails if the server answers with an error.
download() {
    local url="$1"
    local file="$2"
    local header=""
    local authentication=()
    local response

    if [ -n "${CI_JOB_TOKEN:-}" ]; then
        header="JOB-TOKEN: $CI_JOB_TOKEN"
    elif [ -n "${GITLAB_TOKEN:-}" ]; then
        header="Authorization: Bearer $GITLAB_TOKEN"
    fi
    if [ -n "$header" ]; then
        authentication=(--header @-)
    fi
    # the first request with the token, without following a redirect (the expansion keeps an empty
    #   array working with set -u in the bash 3.2 of macOS)
    response=$(printf '%s\n' "$header" |
        curl --fail --silent --show-error --retry 3 --retry-all-errors \
             ${authentication[@]+"${authentication[@]}"} \
             --output "$file" --write-out '%{http_code} %{redirect_url}' "$url") || return 1
    case "$response" in
        3??\ ?*)
            # the redirect without a token
            curl --fail --silent --show-error --retry 3 --retry-all-errors --location \
                 --output "$file" "${response#* }"
            ;;
        3*)
            echo "$url redirects without a location" >&2
            return 1
            ;;
    esac
}

# Node.js: the executable and the licence of the platform, as ci/create-release.sh --with-node puts them
#   into a release
if ! bash "$HERE/download-node.sh" "$WORK/node-downloads" "$PLATFORM" >&2; then
    echo "The download of Node.js for $PLATFORM failed (ci/download-node.sh)" >&2
    exit 1
fi
mkdir -p "$WORK/node/bin"
if [ "$PLATFORM" = windows-x86_64 ]; then
    NODE_EXECUTABLE=node.exe
else
    NODE_EXECUTABLE=node
fi
mv "$WORK/node-downloads/$PLATFORM/bin/$NODE_EXECUTABLE" "$WORK/node/bin/$NODE_EXECUTABLE"
mv "$WORK/node-downloads/$PLATFORM/LICENSE" "$WORK/node/LICENSE"

if [ "$BUILD" = true ]; then
    LANGUAGES_TS="$ROOT/src/languages-ts"
    echo "Building evoal-lang of $LANGUAGES_TS in Docker (node:26-bookworm)" >&2
    # an anonymous volume for node_modules/ of the workspace and of each of its packages, which --rm deletes.
    #   The folders have to exist, as Docker would create them on the machine, on Linux as root
    VOLUMES=()
    for MANIFEST in "$LANGUAGES_TS/package.json" "$LANGUAGES_TS"/*/package.json; do
        NODE_MODULES="$(dirname "$MANIFEST")/node_modules"
        mkdir -p "$NODE_MODULES"
        VOLUMES+=(-v "/repo${NODE_MODULES#"$ROOT"}")
    done
    # a new volume belongs to root, so root gives them to the current user, who then runs npm
    if ! docker run --rm -e HOME=/tmp -e OWNER_USER="$(id -u)" -e OWNER_GROUP="$(id -g)" -v "$ROOT":/repo \
            "${VOLUMES[@]}" -w /repo/src/languages-ts node:26-bookworm sh -c '
                chown "$OWNER_USER:$OWNER_GROUP" node_modules */node_modules &&
                exec setpriv --reuid "$OWNER_USER" --regid "$OWNER_GROUP" --clear-groups \
                    sh -c "npm ci && npm run build && npm run bundle"' >&2; then
        echo "The build of src/languages-ts failed" >&2
        exit 1
    fi
    LANGUAGE_SERVER="$LANGUAGES_TS/language-node/out/language-server"
    LANGUAGE_SERVER_SOURCE="the build of $LANGUAGES_TS"
    COMMIT=$(git -C "$ROOT" rev-parse HEAD 2> /dev/null || echo "not known")
    # the build also reads the JSON schemas of the memory model, from which @evoal/models generates its types
    CHANGES=$(git -C "$ROOT" status --porcelain -- src/languages-ts src/evoal/models/de.evoal.languages/model \
                  src/evoal/plugins/de.evoal.optimisation.api/src/main/resources/de/evoal/optimisation/schemas/memory-model \
                  2> /dev/null || true)
    if [ -n "$CHANGES" ]; then
        echo "evoal-lang of the commit $COMMIT with the uncommitted changes of src/languages-ts, the .ecore files or the memory model schemas" >&2
    else
        echo "evoal-lang of the commit $COMMIT" >&2
    fi
else
    echo "Downloading $ZIP_URL" >&2
    if ! download "$ZIP_URL" "$WORK/evoal-lang.zip"; then
        echo "The download of $ZIP_URL failed. If it is not found (404): evoal:release uploads it on every push to develop (ci/upload-evoal-lang.sh), so that upload may be missing." >&2
        echo "Outside CI, set GITLAB_TOKEN if it needs authentication, or build evoal-lang with --build." >&2
        exit 1
    fi
    # a zip without evoal-develop.txt is no error here (unzip's exit code 11), the checks below name
    #   what is missing
    STATUS=0
    unzip -q "$WORK/evoal-lang.zip" 'language-server/*' evoal-develop.txt -d "$WORK/develop" || STATUS=$?
    if [ "$STATUS" -ne 0 ] && [ "$STATUS" -ne 11 ]; then
        echo "unzip of evoal-lang.zip failed with exit code $STATUS" >&2
        exit 1
    fi
    LANGUAGE_SERVER="$WORK/develop/language-server"
    LANGUAGE_SERVER_SOURCE="$ZIP_URL"
    # the state of evoal-core that the zip comes from, only the lines that ci/upload-evoal-lang.sh writes
    if grep -E '^(commit|version|pipeline)=' "$WORK/develop/evoal-develop.txt" > "$WORK/develop.txt" 2> /dev/null; then
        echo "evoal-lang of evoal-core's develop (evoal-develop/develop/evoal-lang.zip), its evoal-develop.txt:" >&2
        sed 's/^/  /' "$WORK/develop.txt" >&2
    else
        echo "Warning: $ZIP_URL names no state of evoal-core (no commit, version or pipeline in evoal-develop.txt), the log cannot show which state its evoal-lang comes from" >&2
    fi
fi

if [ ! -f "$LANGUAGE_SERVER/evoal-lang.cjs" ]; then
    echo "$LANGUAGE_SERVER_SOURCE has no evoal-lang (language-server/evoal-lang.cjs)" >&2
    exit 1
fi

rm -rf "$FOLDER/node" "$FOLDER/language-server" "$FOLDER/evoal-develop.txt"
mv "$WORK/node" "$FOLDER/node"
cp -R "$LANGUAGE_SERVER" "$FOLDER/language-server"
if [ -s "$WORK/develop.txt" ]; then
    mv "$WORK/develop.txt" "$FOLDER/evoal-develop.txt"
fi

# the version of the Node.js for the log, if it is of this machine's platform and runs on it
if [ "$PLATFORM" != "$HOST_PLATFORM" ]; then
    echo "Node.js: version not logged, as it is the Node.js of $PLATFORM, not of this machine" >&2
elif NODE_VERSION=$("$FOLDER/node/bin/$NODE_EXECUTABLE" --version 2> /dev/null); then
    echo "Node.js: $NODE_VERSION (node --version)" >&2
else
    echo "Node.js: version not known, as node --version does not run on this machine" >&2
fi

echo "$FOLDER"
