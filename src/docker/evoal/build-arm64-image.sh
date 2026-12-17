#!/bin/sh

###############################################################################
# Builds the arm64 runtime image of EvoAl and combines it with the amd64 image
#   of the pipeline into one index. It is the body of the jobs image:evoal:arm64
#   (on the arm64 group runner) and image:evoal:multi-platform (on the amd64
#   runners), and the fallback by hand on an arm64 machine (see README.md).
#
# Usage:
#   build-arm64-image.sh build <package> <image> <digest file> [<version> [<revision>]]
#     Builds the image from the package linux-arm64 (a zip) with the Dockerfile
#     next to this script (build argument PLATFORM=linux-arm64), pushes it to
#     <image> (with a tag) and writes its digest to <digest file>. The labels
#     name <version> and <revision> (default: unknown). It builds with Kaniko
#     where /kaniko/executor exists (the job, on Linux on arm64), otherwise with
#     docker, pushes with docker and takes the digest from the output of the
#     push. It never builds amd64: the published amd64 image is the one that the
#     pipeline built and tested.
#
#   build-arm64-image.sh combine <amd64 image> <arm64 image> <destination>...
#     Combines the amd64 image (its tag, e.g. the version of a release, may
#     already hold an index of an earlier combine, whose amd64 image is taken)
#     and the arm64 image (best by digest) into one index by their digests and
#     pushes it to the destinations: the first gets the index, the others a
#     copy of it with crane, also in another registry (ghcr.io). Before it
#     pushes anything, it checks that both images are of their platform, have
#     the same revision label, and that every destination holds the same amd64
#     image at that moment (as a single image or in an index). A destination
#     that holds another image (e.g. a newer nightly) stops it, as does a
#     missing destination. So the amd64 image keeps the digest that the
#     pipeline built and checked. Kaniko does not build reproducibly, so a
#     retry of image:evoal afterwards pushes an amd64 image with a new digest
#     to the GitLab tags, while ghcr.io keeps the old index, and a new combine
#     alone stops. Retry image:evoal, then image:evoal:github, then
#     image:evoal:multi-platform (see README.md).
#
# Needs crane (go-containerregistry) and, by hand, docker, both logged in to
#   the registries (crane reads the credentials of docker).
###############################################################################

set -eu

DIRECTORY=$(cd "$(dirname "$0")" && pwd -P)
PLATFORM=linux-arm64
USAGE="Usage: $0 build <package> <image> <digest file> [<version> [<revision>]]
       $0 combine <amd64 image> <arm64 image> <destination>..."

fail() {
  echo "$*" >&2
  exit 1
}

# the repository of an image reference: without its tag or digest (a port of the
#   registry is kept)
repository() {
  REFERENCE=${1%@*}
  case "${REFERENCE##*/}" in
    *:*) echo "${REFERENCE%:*}" ;;
    *) echo "$REFERENCE" ;;
  esac
}

# the value of a label in the configuration of an image, which must not be empty
label() {
  LABEL_CONFIG=$(crane config "$1") || fail "The configuration of $1 cannot be read."
  LABEL_VALUE=$(printf '%s\n' "$LABEL_CONFIG" | tr ',' '\n' | sed -n "s/^.*\"$2\": *\"\\([^\"]*\\)\".*$/\\1/p" | head -n 1)
  [ -n "$LABEL_VALUE" ] || fail "$1 has no label $2."
  echo "$LABEL_VALUE"
}

# fails unless the image (by digest) is linux/<architecture>
check_architecture() {
  CONFIG=$(crane config "$1") || fail "The configuration of $1 cannot be read."
  printf '%s\n' "$CONFIG" | grep -Eq "\"architecture\": *\"$2\"" || fail "$1 is not an image for $2."
  printf '%s\n' "$CONFIG" | grep -Eq "\"os\": *\"linux\"" || fail "$1 is not an image for Linux."
}

build() {
  [ $# -ge 3 ] && [ $# -le 5 ] || fail "$USAGE"
  PACKAGE=$1
  IMAGE=$2
  DIGEST_FILE=$3
  VERSION=${4:-unknown}
  REVISION=${5:-unknown}
  [ -f "$PACKAGE" ] || fail "The package $PACKAGE is missing (the package $PLATFORM of the release, a zip)."
  case "$IMAGE" in
    *@*) fail "The image $IMAGE needs a tag, not a digest." ;;
  esac
  case "${IMAGE##*/}" in
    *:*) ;;
    *) fail "The image $IMAGE needs a tag." ;;
  esac

  # the build context is this folder: the Dockerfile takes evoal-<PLATFORM>.zip from it
  CONTEXT_PACKAGE="$DIRECTORY/evoal-$PLATFORM.zip"
  if [ "$(cd "$(dirname "$PACKAGE")" && pwd -P)/$(basename "$PACKAGE")" != "$CONTEXT_PACKAGE" ]; then
    # the copy goes on every exit, also through fail or an interrupt
    trap 'rm -f "$CONTEXT_PACKAGE"' EXIT
    trap 'exit 1' HUP INT TERM
    cp "$PACKAGE" "$CONTEXT_PACKAGE"
  fi

  STATUS=0
  if [ -x /kaniko/executor ]; then
    # Kaniko builds for the platform it runs on, and the RUN steps run there
    case "$(uname -m)" in
      aarch64|arm64) ;;
      *) fail "Kaniko builds the image for the platform it runs on, $(uname -m), not arm64." ;;
    esac
    /kaniko/executor \
      --context "$DIRECTORY" \
      --dockerfile "$DIRECTORY/Dockerfile" \
      --build-arg "PLATFORM=$PLATFORM" \
      --build-arg "EVOAL_VERSION=$VERSION" \
      --build-arg "EVOAL_REVISION=$REVISION" \
      --destination "$IMAGE" \
      --digest-file "$DIGEST_FILE" || STATUS=$?
  else
    # without attestations, which would make the pushed image an index
    { docker build \
        --platform linux/arm64 \
        --provenance=false \
        --sbom=false \
        --build-arg "PLATFORM=$PLATFORM" \
        --build-arg "EVOAL_VERSION=$VERSION" \
        --build-arg "EVOAL_REVISION=$REVISION" \
        --tag "$IMAGE" \
        "$DIRECTORY" \
      && PUSH_OUTPUT=$(docker push "$IMAGE"); } || STATUS=$?
    if [ "$STATUS" -eq 0 ]; then
      # the digest that this push wrote, not the one that the tag holds now:
      #   the last line of the push is "<tag>: digest: sha256:<hex> size: <bytes>"
      printf '%s\n' "$PUSH_OUTPUT"
      printf '%s\n' "$PUSH_OUTPUT" | sed -n 's/^.*: digest: \(sha256:[0-9a-f]\{64\}\) .*$/\1/p' | tail -n 1 > "$DIGEST_FILE"
      [ -s "$DIGEST_FILE" ] || fail "The push of $IMAGE names no digest."
    fi
  fi

  [ "$STATUS" -eq 0 ] || fail "The build of $IMAGE failed."
  echo "Pushed $IMAGE as $(repository "$IMAGE")@$(cat "$DIGEST_FILE")"
}

combine() {
  [ $# -ge 3 ] || fail "$USAGE"
  AMD64_IMAGE=$1
  ARM64_IMAGE=$2
  shift 2

  AMD64_REPOSITORY=$(repository "$AMD64_IMAGE")
  AMD64_DIGEST=$(crane digest --platform linux/amd64 "$AMD64_IMAGE") || fail "$AMD64_IMAGE cannot be read."
  AMD64="$AMD64_REPOSITORY@$AMD64_DIGEST"
  check_architecture "$AMD64" amd64
  ARM64_REPOSITORY=$(repository "$ARM64_IMAGE")
  ARM64_DIGEST=$(crane digest --platform linux/arm64 "$ARM64_IMAGE") || fail "$ARM64_IMAGE cannot be read."
  ARM64="$ARM64_REPOSITORY@$ARM64_DIGEST"
  check_architecture "$ARM64" arm64
  echo "amd64: $AMD64"
  echo "arm64: $ARM64"

  AMD64_REVISION=$(label "$AMD64" org.opencontainers.image.revision)
  ARM64_REVISION=$(label "$ARM64" org.opencontainers.image.revision)
  [ "$AMD64_REVISION" = "$ARM64_REVISION" ] \
    || fail "The images are of different revisions: amd64 '$AMD64_REVISION', arm64 '$ARM64_REVISION'."

  for DESTINATION in "$@"; do
    HELD=$(crane digest --platform linux/amd64 "$DESTINATION") || fail "$DESTINATION cannot be read."
    [ "$HELD" = "$AMD64_DIGEST" ] \
      || fail "$DESTINATION holds the amd64 image $HELD, not $AMD64_DIGEST: nothing pushed."
  done

  # an OCI index, unless both images have the media types of Docker
  BASE=""
  DOCKER_TYPE=application/vnd.docker.distribution.manifest.v2+json
  if crane manifest "$AMD64" | grep -q "\"mediaType\": *\"$DOCKER_TYPE\"" \
     && crane manifest "$ARM64" | grep -q "\"mediaType\": *\"$DOCKER_TYPE\""; then
    BASE=--docker-empty-base
  fi
  FIRST=$1
  shift
  # shellcheck disable=SC2086 # BASE is one option or none
  crane index append $BASE --manifest "$AMD64" --manifest "$ARM64" --tag "$FIRST"
  INDEX_DIGEST=$(crane digest "$FIRST")
  INDEX="$(repository "$FIRST")@$INDEX_DIGEST"
  echo "Pushed the index $INDEX to $FIRST"
  for DESTINATION in "$@"; do
    crane copy "$INDEX" "$DESTINATION"
    [ "$(crane digest "$DESTINATION")" = "$INDEX_DIGEST" ] || fail "$DESTINATION does not hold the index $INDEX_DIGEST."
    echo "Copied the index to $DESTINATION"
  done
}

COMMAND=${1:-}
[ $# -gt 0 ] && shift
case "$COMMAND" in
  build) build "$@" ;;
  combine) combine "$@" ;;
  *) fail "$USAGE" ;;
esac
