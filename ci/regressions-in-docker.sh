#!/bin/sh

###############################################################################
# Builds EvoAl and runs the regressions in the EvoAl CI image, i.e., in the
#   same environment as the pipeline, e.g., to reproduce a pipeline failure.
#   The results do not depend on the platform, so
#   `mvn -f src/evoal/pom.xml -Pregressions verify` gives the same results
#   locally, with the same preconditions (see Requirements), but with the
#   Node.js of the local platform in node-downloads.
#
# Usage: ci/regressions-in-docker.sh [--update] [--examples]
#   --update    rewrites the references (expected/) instead of comparing.
#   --examples  also runs the examples (as the pipelines of develop and of
#               the merge request into release do).
#
# Requirements:
#   - a running Docker daemon, logged in to the GitLab registry
#     (docker login gitlab.informatik.uni-bremen.de:5005)
#   - the languages installed in the local Maven repository
#     (mvn -f src/languages/pom.xml flatten:flatten install)
#   - the bundle of evoal-lang, as a run reads its configuration through it:
#     `npm ci && npm run build && npm run bundle` in src/languages-ts, e.g.,
#     in Docker with node:26-bookworm
#   - the Node.js of the image's platform:
#     `ci/download-node.sh node-downloads linux-x86_64`
#   Without the last two, the release (ci/create-release.sh --with-node) fails.
#
# The default image is pulled each time, so that an old local copy is not
#   used, which needs the registry login and the network. An image given in
#   EVOAL_IMAGE is used as it is, e.g., one built locally. Offline, or to use
#   the cached copy, set EVOAL_IMAGE to the default tag. EVOAL_IMAGE is also
#   the name of the CI variable, so a shell that exports it gets no forced pull.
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

UPDATE=false
EXAMPLES=false
for ARGUMENT in "$@"; do
    case "$ARGUMENT" in
        --update)   UPDATE=true ;;
        --examples) EXAMPLES=true ;;
        *)          echo "Unknown argument: $ARGUMENT" >&2; exit 1 ;;
    esac
done

docker run --rm --init \
    --pull "$PULL" \
    --platform linux/amd64 \
    --volume "$ROOT:/work" \
    --volume "$MAVEN_REPOSITORY:/root/.m2/repository" \
    --workdir /work \
    "$IMAGE" \
    mvn --batch-mode -f src/evoal/pom.xml -Pregressions -Devoal.regressions.update="$UPDATE" -Devoal.regressions.examples="$EXAMPLES" verify
