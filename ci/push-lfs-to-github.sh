#!/bin/bash
#
# Pushes the Git LFS objects of the current ref to the given GitHub repositories (the public copy of
#   this repository, #224). The push mirror of GitLab copies the code over SSH, which does not
#   transfer Git LFS objects, and GitHub refuses a push that refers to a Git LFS object it does not
#   have, so this script pushes them over HTTPS. GitHub accepts an object only once, so the script
#   uploads the objects that GitHub does not have yet. Taken from evoal-benchmark-suites.
#
# The objects are fetched from GitLab once and pushed to the repositories in the given order. The
#   script stops at the first failed push, so a repository given earlier has its objects already.
#
# Needs bash, git, git-lfs, a clone with the whole history (GIT_DEPTH: 0), the variables CI_COMMIT_SHA
#   and CI_COMMIT_TAG or CI_COMMIT_BRANCH of GitLab, and GITHUB_TOKEN (fine-grained token, contents
#   read and write on the given repositories). ci/push-lfs-to-github-test.sh tests it.
#
# Usage: ci/push-lfs-to-github.sh <owner/repository>...
#
set -euo pipefail

if [ "$#" -eq 0 ]; then
    echo "No GitHub repository given. Usage: ci/push-lfs-to-github.sh <owner/repository>..." >&2
    exit 1
fi
# the names go into a URL together with the token, so only plain owner/repository names, without parts
#   of dots only (.. would change the path)
NAME='^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$'
DOTS='(^|/)\.+(/|$)'
for REPOSITORY in "$@"; do
    if ! [[ "$REPOSITORY" =~ $NAME ]] || [[ "$REPOSITORY" =~ $DOTS ]]; then
        echo "Not a GitHub repository (owner/repository): '$REPOSITORY'" >&2
        exit 1
    fi
done

: "${GITHUB_TOKEN:?GITHUB_TOKEN is not set}"
REF=${CI_COMMIT_TAG:-${CI_COMMIT_BRANCH:?neither CI_COMMIT_TAG nor CI_COMMIT_BRANCH is set}}
# the commit, since the CI checks out a detached HEAD without the branch
COMMIT=${CI_COMMIT_SHA:?CI_COMMIT_SHA is not set}

# the objects of every commit of the ref, also of its history, which the copies on GitHub have as well
git lfs fetch --all origin "$COMMIT"

# the token in the remote's URL, never printed (no tracing, git prints URLs without the password). The
#   trap removes the remote also when a push fails, so the token does not stay in .git/config.
set +x
git remote remove github 2> /dev/null || true
trap 'git remote remove github 2> /dev/null || true' EXIT
for REPOSITORY in "$@"; do
    git remote add github "https://x-access-token:${GITHUB_TOKEN}@github.com/${REPOSITORY}.git"
    git lfs push --all github "$COMMIT"
    git remote remove github
    echo "Pushed the Git LFS objects of $REF to github.com/$REPOSITORY"
done
