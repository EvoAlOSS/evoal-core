#!/bin/sh

###############################################################################
# Builds EvoAl and runs the regressions in the EvoAl CI image, i.e., in the
#   same environment as the pipeline, e.g., to reproduce a pipeline failure.
#   The results do not depend on the platform, so
#   `mvn -f src/evoal/pom.xml -Pregressions verify` gives the same results
#   locally, with the same preconditions (see Requirements), but with the
#   Node.js of the local platform in node-downloads and an EVOAL_LANG_HOME
#   of `ci/setup-evoal-lang.sh --build <folder>`.
#
# Usage: ci/regressions-in-docker.sh [--update] [--examples] [--reuse-evoal-lang]
#   --update            rewrites the references (expected/) instead of
#                       comparing.
#   --examples          also runs the examples (as the pipelines of develop and
#                       of the merge request into release do).
#   --reuse-evoal-lang  takes evoal-lang-docker/ of an earlier call as it is
#                       instead of building it, e.g. offline (see below). It
#                       fails if the folder is missing or incomplete. Leave it
#                       out after a change of src/languages-ts or of the .ecore
#                       files, as the script does not compare them.
#
# Requirements:
#   - a running Docker daemon, logged in to the GitLab registry
#     (docker login gitlab.informatik.uni-bremen.de:5005)
#   - the languages installed in the local Maven repository
#     (mvn -f src/languages/pom.xml flatten:flatten install)
#   - the Node.js of the image's platform:
#     `ci/download-node.sh node-downloads linux-x86_64`
#   Without the last one, the release (ci/create-release.sh --with-node)
#   fails.
#
# The unit tests read their DSL files through evoal-lang and need
#   EVOAL_LANG_HOME, as in the pipeline (.evoal-lang-home). Before the
#   container starts, `ci/setup-evoal-lang.sh --build --platform linux-x86_64`
#   builds evoal-lang of src/languages-ts in Docker (node:26-bookworm) and
#   fills the git-ignored folder evoal-lang-docker/ with it and the Node.js
#   of the container's platform, also on a machine of another platform. The
#   container mounts the folder as /evoal-lang, its EVOAL_LANG_HOME. The
#   build also leaves the bundle of evoal-lang in src/languages-ts, which the
#   release takes, as a run reads its configuration through it. The build
#   needs the network (npm ci and the Node.js from nodejs.org). With
#   --reuse-evoal-lang there is no build: the unit tests take the folder and
#   the release the bundle that src/languages-ts has from the last build.
#
# The default image is pulled each time, so that an old local copy is not
#   used, which needs the registry login and the network. An image given in
#   EVOAL_IMAGE is used as it is, e.g., one built locally. Offline, or to use
#   the cached copy, set EVOAL_IMAGE to the default tag, offline also with
#   --reuse-evoal-lang. EVOAL_IMAGE is also the name of the CI variable, so a
#   shell that exports it gets no forced pull.
#
# The container runs as linux/amd64, also on Apple silicon, as the pipeline
#   does, so evoal-lang-docker/ gets the Node.js of linux-x86_64.
#
# The container runs with --init: in the image, mvn ends with `exec java`, so
#   without it Java is PID 1 and reaps no orphans. A killed process whose
#   parent has ended then stays a zombie, and a test that waits for its end
#   (EvoalLangTest) runs into its time-out.
###############################################################################

set -e -u

DEFAULT_IMAGE=gitlab.informatik.uni-bremen.de:5005/evoal/source/evoal-core/evoal/maven-with-bash:3.9.15
if [ -n "${EVOAL_IMAGE:-}" ]; then
    IMAGE=$EVOAL_IMAGE
    PULL=missing
else
    IMAGE=$DEFAULT_IMAGE
    PULL=always
fi
MAVEN_REPOSITORY=${MAVEN_REPOSITORY:-$HOME/.m2/repository}
ROOT=$( cd -- "$(dirname "$0")/.." >/dev/null 2>&1 ; pwd -P )
# the platform of the container and of its Node.js
DOCKER_PLATFORM=linux/amd64
NODE_PLATFORM=linux-x86_64
EVOAL_LANG_FOLDER="$ROOT/evoal-lang-docker"

UPDATE=false
EXAMPLES=false
REUSE_EVOAL_LANG=false
for ARGUMENT in "$@"; do
    case "$ARGUMENT" in
        --update)           UPDATE=true ;;
        --examples)         EXAMPLES=true ;;
        --reuse-evoal-lang) REUSE_EVOAL_LANG=true ;;
        *)                  echo "Unknown argument: $ARGUMENT" >&2; exit 1 ;;
    esac
done

if [ "$REUSE_EVOAL_LANG" = true ]; then
    for FILE in node/bin/node language-server/evoal-lang.cjs; do
        if [ ! -s "$EVOAL_LANG_FOLDER/$FILE" ]; then
            echo "--reuse-evoal-lang needs $EVOAL_LANG_FOLDER of an earlier call, but it has no $FILE. Run the script once without the option, which needs the network." >&2
            exit 1
        fi
    done
    echo "Taking evoal-lang and Node.js from $EVOAL_LANG_FOLDER as they are (--reuse-evoal-lang)" >&2
else
    bash "$ROOT/ci/setup-evoal-lang.sh" --build --platform "$NODE_PLATFORM" "$EVOAL_LANG_FOLDER" > /dev/null
fi

docker run --rm --init \
    --pull "$PULL" \
    --platform "$DOCKER_PLATFORM" \
    --volume "$ROOT:/work" \
    --volume "$MAVEN_REPOSITORY:/root/.m2/repository" \
    --volume "$EVOAL_LANG_FOLDER:/evoal-lang:ro" \
    --env EVOAL_LANG_HOME=/evoal-lang \
    --workdir /work \
    "$IMAGE" \
    mvn --batch-mode -f src/evoal/pom.xml -Pregressions -Devoal.regressions.update="$UPDATE" -Devoal.regressions.examples="$EXAMPLES" verify
