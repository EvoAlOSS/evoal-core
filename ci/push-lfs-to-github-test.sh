#!/bin/bash
#
# Tests ci/push-lfs-to-github.sh with a stub git, as github:lfs runs only on develop, release and tags.
#   Taken from evoal-benchmark-suites, run it by hand after a change of the script.
#   The stub logs its calls, keeps the remotes in a file, fails "remote add" for an existing remote and
#   "remote remove" for a missing one, as git does, and fails "lfs push" for the repository in
#   FAIL_PUSH_FOR. The cases: no repository, invalid names and a missing token fail before any git
#   call, two repositories get one fetch and one push each in the given order, a failed second push
#   fails the script after the first push, a failed first push stops before the second repository,
#   a remote left by an earlier run is replaced, and no case leaves the remote with the token behind
#   or prints the token.
#
# Needs bash.
#
# Usage: ci/push-lfs-to-github-test.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOKEN="test-token-4711"
COMMIT="0123456789abcdef"
FAILURES=0

mkdir -p "$WORK/bin"
cat > "$WORK/bin/git" << 'EOF'
#!/bin/bash
echo "git $*" >> "$STUB_LOG"
touch "$STUB_REMOTES"
case "$1 $2" in
    "remote add")
        if grep -q "^$3 " "$STUB_REMOTES"; then echo "error: remote $3 already exists." >&2; exit 3; fi
        echo "$3 $4" >> "$STUB_REMOTES" ;;
    "remote remove")
        if ! grep -q "^$3 " "$STUB_REMOTES"; then echo "error: No such remote: '$3'" >&2; exit 2; fi
        grep -v "^$3 " "$STUB_REMOTES" > "$STUB_REMOTES.new" || true
        mv "$STUB_REMOTES.new" "$STUB_REMOTES" ;;
    "lfs fetch") ;;
    "lfs push")
        URL=$(grep "^$4 " "$STUB_REMOTES" | cut -d' ' -f2)
        if [ -n "${FAIL_PUSH_FOR:-}" ] && [[ "$URL" == *"/$FAIL_PUSH_FOR.git" ]]; then
            echo "push failed" >&2
            exit 1
        fi ;;
    *) echo "unexpected git call: $*" >&2; exit 9 ;;
esac
EOF
chmod +x "$WORK/bin/git"

# run <case> [variable=value ...] -- <arguments>: runs the script for the case in its own folder, with
#   the stub first on the PATH. Leaves the exit code in $WORK/<case>/code and the script's own output
#   (stdout and stderr) in $WORK/<case>/output.
run() {
    local name=$1
    shift
    local settings=()
    while [ "$1" != "--" ]; do
        settings+=("$1")
        shift
    done
    shift
    mkdir -p "$WORK/$name"
    : > "$WORK/$name/log"
    local code=0
    (cd "$WORK/$name" && env -u CI_COMMIT_TAG PATH="$WORK/bin:$PATH" STUB_LOG="$WORK/$name/log" \
        STUB_REMOTES="$WORK/$name/remotes" GITHUB_TOKEN="$TOKEN" CI_COMMIT_BRANCH=develop \
        CI_COMMIT_SHA="$COMMIT" ${settings[@]+"${settings[@]}"} \
        bash "$HERE/push-lfs-to-github.sh" "$@") > "$WORK/$name/output" 2>&1 || code=$?
    echo "$code" > "$WORK/$name/code"
}

# check <case> <description> <condition...>: counts a failure if the condition fails
check() {
    local name=$1 description=$2
    shift 2
    if "$@"; then
        echo "ok $name: $description"
    else
        echo "FAILED $name: $description" >&2
        sed 's/^/    /' "$WORK/$name/output" >&2
        FAILURES=$((FAILURES + 1))
    fi
}

failed() { [ "$(cat "$WORK/$1/code")" != "0" ]; }
succeeded() { [ "$(cat "$WORK/$1/code")" = "0" ]; }
says() { grep -q -- "$2" "$WORK/$1/output"; }
no_git_call() { [ ! -s "$WORK/$1/log" ]; }
no_remote_left() { [ ! -s "$WORK/$1/remotes" ]; }
token_not_printed() { ! grep -q -- "$TOKEN" "$WORK/$1/output"; }

run no-repository --
check no-repository "fails" failed no-repository
check no-repository "names the problem" says no-repository "No GitHub repository given"
check no-repository "calls no git" no_git_call no-repository

for NAME in "owner" "owner/repository/more" "owner/repo@evil.example" "https://github.com/owner/repository" \
        "owner/repo?x=1" "../repository" "owner/.." "./."; do
    run invalid-name -- EvoAlOSS/evoal-core "$NAME"
    check invalid-name "fails for '$NAME'" failed invalid-name
    check invalid-name "names '$NAME'" says invalid-name "Not a GitHub repository (owner/repository): '$NAME'"
    check invalid-name "calls no git for '$NAME'" no_git_call invalid-name
done

run no-token GITHUB_TOKEN= -- EvoAlOSS/evoal-core
check no-token "fails" failed no-token
check no-token "names the token" says no-token "GITHUB_TOKEN is not set"
check no-token "calls no git" no_git_call no-token

run two -- EvoAlOSS/one EvoAlOSS/two
EXPECTED="git lfs fetch --all origin $COMMIT
git remote remove github
git remote add github https://x-access-token:$TOKEN@github.com/EvoAlOSS/one.git
git lfs push --all github $COMMIT
git remote remove github
git remote add github https://x-access-token:$TOKEN@github.com/EvoAlOSS/two.git
git lfs push --all github $COMMIT
git remote remove github
git remote remove github"
check two "succeeds" succeeded two
check two "one fetch, one push per repository in the given order" [ "$(cat "$WORK/two/log")" = "$EXPECTED" ]
check two "reports both repositories in order" [ "$(grep '^Pushed' "$WORK/two/output")" = "Pushed the Git LFS objects of develop to github.com/EvoAlOSS/one
Pushed the Git LFS objects of develop to github.com/EvoAlOSS/two" ]
check two "leaves no remote" no_remote_left two
check two "does not print the token" token_not_printed two

run second-fails FAIL_PUSH_FOR=EvoAlOSS/two -- EvoAlOSS/one EvoAlOSS/two
check second-fails "fails" failed second-fails
check second-fails "pushed the first repository" says second-fails "to github.com/EvoAlOSS/one$"
check second-fails "does not report the second repository" eval "! grep -q 'to github.com/EvoAlOSS/two' '$WORK/second-fails/output'"
check second-fails "leaves no remote" no_remote_left second-fails
check second-fails "does not print the token" token_not_printed second-fails

run first-fails FAIL_PUSH_FOR=EvoAlOSS/one -- EvoAlOSS/one EvoAlOSS/two
check first-fails "fails" failed first-fails
check first-fails "does not push the second repository" eval "! grep -q 'EvoAlOSS/two' '$WORK/first-fails/log'"
check first-fails "reports no repository" eval "! grep -q '^Pushed' '$WORK/first-fails/output'"
check first-fails "leaves no remote" no_remote_left first-fails
check first-fails "does not print the token" token_not_printed first-fails

# a remote github left by an earlier run (e.g. a cancelled job in a kept build folder)
mkdir -p "$WORK/stale-remote"
echo "github https://x-access-token:old-token@github.com/EvoAlOSS/old.git" > "$WORK/stale-remote/remotes"
run stale-remote -- EvoAlOSS/one
check stale-remote "succeeds" succeeded stale-remote
check stale-remote "removes the old remote before the push" [ "$(sed -n 2,3p "$WORK/stale-remote/log")" = "git remote remove github
git remote add github https://x-access-token:$TOKEN@github.com/EvoAlOSS/one.git" ]
check stale-remote "leaves no remote" no_remote_left stale-remote

run tag CI_COMMIT_TAG=2027.4.0 -- EvoAlOSS/one
check tag "names the tag" says tag "Pushed the Git LFS objects of 2027.4.0 to github.com/EvoAlOSS/one"

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of push-lfs-to-github.sh failed" >&2
    exit 1
fi
echo "All checks of push-lfs-to-github.sh work"
