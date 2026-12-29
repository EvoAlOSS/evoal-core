#!/usr/bin/env bash
#
# Tests ci/setup-evoal-lang.sh with stubs, as the zip of the package registry, Node.js and the build in
#   Docker are large or slow. The test copies the script into a temporary repository next to a stub
#   ci/download-node.sh, which logs its arguments and writes a Node.js that prints its platform, and puts a
#   stub curl, uname, docker and git in front of the PATH. The stub curl logs the URL and the header of each
#   request and answers the URL of evoal-develop/develop/evoal-lang.zip with the zip that the case names
#   (STUB_DEVELOP, 404 if the case names none) and, with STUB_REDIRECT, every request to the registry with
#   a redirect to another host, as GitLab does for object storage. The stub uname reports Linux on x86_64
#   unless the case says otherwise. The stub docker logs its arguments and writes an evoal-lang.cjs into the
#   language-server/ of the mounted repository, whose src/languages-ts has a package.json, two packages and
#   the node_modules/ of the machine, the stub git names a fixed commit and, with STUB_CHANGES,
#   uncommitted changes.
#
# The cases: the zip of develop in and outside CI (the token of each), the platform from uname, a folder of
#   an earlier run, whose node/, language-server/ and evoal-develop.txt are replaced and whose other files
#   stay, the exit code 11 of unzip for a zip without evoal-develop.txt, which only warns, a zip without
#   evoal-lang.cjs, a broken zip, a missing zip (404) and a failed download of Node.js, which fail, a
#   redirect, which is followed without the token, a Node.js that does not run on the machine, which only
#   the log names, the build in Docker (--build) with and without uncommitted changes and a failed build, a
#   relative folder, and that only the absolute folder goes to standard output. --platform: the Node.js of
#   another platform than the machine's, which the script does not start, also with --build before or
#   after it and on a machine without a Node.js of EvoAl, the platform of the machine, which it starts, and
#   an unknown or a missing platform, which fail.
#
# Needs bash, zip and unzip.
#
# Usage: ci/setup-evoal-lang-test.sh
#
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
if ! command -v zip > /dev/null 2>&1; then
    echo "$0 needs zip, which is not installed" >&2
    exit 1
fi

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOKEN="test-token-4711"
API="https://gitlab.example/api/v4"
DEVELOP_URL="$API/projects/30380/packages/generic/evoal-develop/develop/evoal-lang.zip"
COMMIT="0123456789abcdef0123456789abcdef01234567"
STATE="commit=$COMMIT
version=2027.4.0-rc1-SNAPSHOT
pipeline=https://gitlab.example/evoal/source/evoal-core/-/pipelines/1"
FAILURES=0

# the repository with the script and a stub ci/download-node.sh
mkdir -p "$WORK/repository/ci" "$WORK/bin" "$WORK/zips"
mkdir -p "$WORK/repository/src/languages-ts/language" "$WORK/repository/src/languages-ts/models" \
    "$WORK/repository/src/languages-ts/scripts" "$WORK/repository/src/languages-ts/node_modules"
for MANIFEST in package.json language/package.json models/package.json; do
    echo "{}" > "$WORK/repository/src/languages-ts/$MANIFEST"
done
echo "of the machine" > "$WORK/repository/src/languages-ts/node_modules/kept.txt"
cp "$HERE/setup-evoal-lang.sh" "$WORK/repository/ci/setup-evoal-lang.sh"
cat > "$WORK/repository/ci/download-node.sh" << 'EOF'
#!/bin/bash
echo "download-node.sh $*" >> "$STUB_LOG"
if [ -n "${STUB_NODE_FAILS:-}" ]; then
    echo "An archive of Node.js does not match its checksum." >&2
    exit 1
fi
echo "Downloading Node.js for $2"
executable=node
if [ "$2" = windows-x86_64 ]; then executable=node.exe; fi
mkdir -p "$1/$2/bin"
printf '#!/bin/sh\necho v26.0.0-%s\nexit %s\n' "$2" "${STUB_NODE_EXIT:-0}" > "$1/$2/bin/$executable"
chmod 755 "$1/$2/bin/$executable"
echo "licence of Node.js" > "$1/$2/LICENSE"
EOF

cat > "$WORK/bin/curl" << 'EOF'
#!/bin/bash
output=""
url=""
write_out=false
header="none"
while [ $# -gt 0 ]; do
    case "$1" in
        --output) output="$2"; shift 2 ;;
        --header)
            if [ "$2" = "@-" ]; then header=$(cat); else header="$2"; fi
            shift 2 ;;
        --write-out) write_out=true; shift 2 ;;
        --retry) shift 2 ;;
        -*) shift ;;
        *) url="$1"; shift ;;
    esac
done
echo "$url header=$header" >> "$STUB_LOG"
if [ -n "${STUB_REDIRECT:-}" ] && [[ "$url" == https://gitlab.example/* ]]; then
    : > "$output"
    if [ "$write_out" = true ]; then printf '302 https://storage.example/%s' "${url#https://gitlab.example/}"; fi
    exit 0
fi
case "$url" in
    */evoal-develop/develop/evoal-lang.zip) zip="${STUB_DEVELOP:-}" ;;
    *) zip="" ;;
esac
if [ -z "$zip" ]; then
    echo "curl: (22) The requested URL returned error: 404" >&2
    exit 22
fi
cp "$STUB_ZIPS/$zip" "$output"
if [ "$write_out" = true ]; then printf '200 '; fi
EOF
cat > "$WORK/bin/uname" << 'EOF'
#!/bin/bash
case "$1" in
    -s) echo "${STUB_UNAME_S:-Linux}" ;;
    -m) echo "${STUB_UNAME_M:-x86_64}" ;;
    *) echo "unexpected uname call: $*" >&2; exit 9 ;;
esac
EOF
cat > "$WORK/bin/docker" << 'EOF'
#!/bin/bash
echo "docker $*" >> "$STUB_LOG"
if [ -n "${STUB_DOCKER_FAILS:-}" ]; then
    echo "npm error code ERESOLVE" >&2
    exit 1
fi
repository=""
while [ $# -gt 0 ]; do
    case "$1" in
        -v) if [[ "$2" == *:/repo ]]; then repository="${2%%:/repo}"; fi; shift 2 ;;
        *) shift ;;
    esac
done
mkdir -p "$repository/src/languages-ts/language-node/out/language-server"
echo "// build" > "$repository/src/languages-ts/language-node/out/language-server/evoal-lang.cjs"
echo "bundled"
EOF
cat > "$WORK/bin/git" << 'EOF'
#!/bin/bash
case "$*" in
    *rev-parse\ HEAD*) echo "fedcba9876543210fedcba9876543210fedcba98" ;;
    *status\ --porcelain*) if [ -n "${STUB_CHANGES:-}" ]; then echo " M src/languages-ts/language/src/validator.ts"; fi ;;
    *) echo "unexpected git call: $*" >&2; exit 9 ;;
esac
EOF
chmod +x "$WORK/bin/curl" "$WORK/bin/uname" "$WORK/bin/docker" "$WORK/bin/git"

# zip <name> <folder of WORK/content>: zips the content of the folder as WORK/zips/<name>
make_zip() {
    (cd "$WORK/content/$2" && zip -q -r "$WORK/zips/$1" .)
}

# lang <file> <text>: an evoal-lang.cjs that names where it comes from
lang_stub() {
    mkdir -p "$(dirname "$1")"
    echo "// $2" > "$1"
}

C="$WORK/content"
lang_stub "$C/develop/language-server/evoal-lang.cjs" develop
printf '%s\nother=not kept\n' "$STATE" > "$C/develop/evoal-develop.txt"
echo "not extracted" > "$C/develop/LICENSE.md"
make_zip develop.zip develop

lang_stub "$C/develop-no-txt/language-server/evoal-lang.cjs" develop
make_zip develop-no-txt.zip develop-no-txt

lang_stub "$C/develop-no-cjs/language-server/main.cjs" develop
echo "$STATE" > "$C/develop-no-cjs/evoal-develop.txt"
make_zip develop-no-cjs.zip develop-no-cjs

echo "not a zip" > "$WORK/zips/broken.zip"

# run <case> [variable=value ...] -- <arguments>: runs the script for the case in its own folder with
#   the stubs first on the PATH, without the variables of a CI job, with the zip of develop unless the
#   case sets STUB_DEVELOP. Leaves the exit code in $WORK/<case>/code, standard output in
#   $WORK/<case>/stdout and standard error in $WORK/<case>/stderr.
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
    (cd "$WORK/$name" && env -u CI_JOB_TOKEN -u GITLAB_TOKEN -u STUB_REDIRECT -u STUB_UNAME_S -u STUB_UNAME_M \
        -u STUB_NODE_FAILS -u STUB_NODE_EXIT -u STUB_DOCKER_FAILS -u STUB_CHANGES \
        PATH="$WORK/bin:$PATH" CI_API_V4_URL="$API" STUB_LOG="$WORK/$name/log" STUB_ZIPS="$WORK/zips" \
        STUB_DEVELOP=develop.zip ${settings[@]+"${settings[@]}"} \
        bash "$WORK/repository/ci/setup-evoal-lang.sh" "$@") \
        < /dev/null > "$WORK/$name/stdout" 2> "$WORK/$name/stderr" || code=$?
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
        echo "  standard output:" >&2
        sed 's/^/    /' "$WORK/$name/stdout" >&2
        echo "  standard error:" >&2
        sed 's/^/    /' "$WORK/$name/stderr" >&2
        echo "  requests:" >&2
        sed 's/^/    /' "$WORK/$name/log" >&2
        FAILURES=$((FAILURES + 1))
    fi
}

failed() { [ "$(cat "$WORK/$1/code")" != "0" ]; }
succeeded() { [ "$(cat "$WORK/$1/code")" = "0" ]; }
says() { grep -q -F -- "$2" "$WORK/$1/stderr"; }
does_not_say() { ! says "$1" "$2"; }
# standard output is the absolute folder and nothing else
prints_only() { [ "$(cat "$WORK/$1/stdout")" = "$2" ] && [ "$(wc -l < "$WORK/$1/stdout")" -eq 1 ]; }
prints_nothing() { [ ! -s "$WORK/$1/stdout" ]; }
lang_from() { [ "$(cat "$WORK/$1/lang/language-server/evoal-lang.cjs")" = "// $2" ]; }
node_from() { [ "$("$WORK/$1/lang/node/bin/${3:-node}")" = "v26.0.0-$2" ]; }
state_kept() { [ "$(cat "$WORK/$1/lang/evoal-develop.txt")" = "$STATE" ]; }
no_state() { [ ! -e "$WORK/$1/lang/evoal-develop.txt" ]; }
token_not_printed() { ! grep -q -F -- "$TOKEN" "$WORK/$1/stdout" "$WORK/$1/stderr"; }
headers() { [ "$(grep ' header=' "$WORK/$1/log" | sed 's/.* header=/header=/' | sort -u)" = "$2" ]; }

# the zip of develop in a CI job
run ci CI_JOB_TOKEN="$TOKEN" -- "$WORK/ci/lang"
check ci "succeeds" succeeded ci
check ci "prints only the folder" prints_only ci "$WORK/ci/lang"
check ci "asks ci/download-node.sh for the platform" grep -q -E '^download-node.sh .*/node-downloads linux-x86_64$' "$WORK/ci/log"
check ci "requests the zip of develop" grep -q -F "$DEVELOP_URL header=" "$WORK/ci/log"
check ci "evoal-lang of the zip of develop" lang_from ci develop
check ci "Node.js of ci/download-node.sh" node_from ci linux-x86_64
check ci "keeps the licence of Node.js" [ -f "$WORK/ci/lang/node/LICENSE" ]
check ci "takes only language-server/ of the zip" [ ! -e "$WORK/ci/lang/LICENSE.md" ]
check ci "logs the commit, version and pipeline" says ci "  $(echo "$STATE" | head -1)"
check ci "logs the version of Node.js" says ci "Node.js: v26.0.0-linux-x86_64 (node --version)"
check ci "keeps commit, version and pipeline in evoal-develop.txt" state_kept ci
check ci "sends the job token" headers ci "header=JOB-TOKEN: $TOKEN"
check ci "does not print the token" token_not_printed ci

run outside-ci -- "$WORK/outside-ci/lang"
check outside-ci "succeeds" succeeded outside-ci
check outside-ci "sends no token" headers outside-ci "header=none"

run gitlab-token GITLAB_TOKEN="$TOKEN" -- "$WORK/gitlab-token/lang"
check gitlab-token "succeeds" succeeded gitlab-token
check gitlab-token "sends GITLAB_TOKEN as a bearer token" headers gitlab-token "header=Authorization: Bearer $TOKEN"
check gitlab-token "does not print the token" token_not_printed gitlab-token

# a folder of an earlier run
mkdir -p "$WORK/again/lang/node/old" "$WORK/again/lang/language-server/old"
echo "old state" > "$WORK/again/lang/evoal-develop.txt"
echo "kept" > "$WORK/again/lang/other.txt"
run again -- "$WORK/again/lang"
check again "succeeds" succeeded again
check again "replaces node/" [ ! -e "$WORK/again/lang/node/old" ]
check again "replaces language-server/" [ ! -e "$WORK/again/lang/language-server/old" ]
check again "replaces evoal-develop.txt" state_kept again
check again "leaves the rest of the folder" [ "$(cat "$WORK/again/lang/other.txt")" = "kept" ]

run linux-arm64 STUB_UNAME_M=aarch64 -- "$WORK/linux-arm64/lang"
check linux-arm64 "takes Node.js of linux-arm64" node_from linux-arm64 linux-arm64
run macos STUB_UNAME_S=Darwin STUB_UNAME_M=arm64 -- "$WORK/macos/lang"
check macos "takes Node.js of macosx-arm64" node_from macos macosx-arm64
run macos-intel STUB_UNAME_S=Darwin STUB_UNAME_M=x86_64 -- "$WORK/macos-intel/lang"
check macos-intel "takes Node.js of macosx-x86_64" node_from macos-intel macosx-x86_64
run windows STUB_UNAME_S=MINGW64_NT-10.0-26100 STUB_UNAME_M=x86_64 -- "$WORK/windows/lang"
check windows "succeeds" succeeded windows
check windows "takes node.exe of windows-x86_64" node_from windows windows-x86_64 node.exe
run other-platform STUB_UNAME_S=FreeBSD -- "$WORK/other-platform/lang"
check other-platform "fails" failed other-platform
check other-platform "names the platform" says other-platform "There is no Node.js of EvoAl for FreeBSD on x86_64"
check other-platform "downloads nothing" [ ! -s "$WORK/other-platform/log" ]

# the zip has no evoal-develop.txt: unzip ends with exit code 11, which the script tolerates
run no-state-file STUB_DEVELOP=develop-no-txt.zip -- "$WORK/no-state-file/lang"
check no-state-file "succeeds" succeeded no-state-file
check no-state-file "prints only the folder" prints_only no-state-file "$WORK/no-state-file/lang"
check no-state-file "warns" says no-state-file "Warning: $DEVELOP_URL names no state of evoal-core"
check no-state-file "keeps no evoal-develop.txt" no_state no-state-file

run no-lang STUB_DEVELOP=develop-no-cjs.zip -- "$WORK/no-lang/lang"
check no-lang "fails" failed no-lang
check no-lang "names the missing evoal-lang" says no-lang "$DEVELOP_URL has no evoal-lang (language-server/evoal-lang.cjs)"
check no-lang "prints nothing" prints_nothing no-lang
check no-lang "leaves no evoal-lang" [ ! -e "$WORK/no-lang/lang/language-server" ]
check no-lang "leaves no Node.js" [ ! -e "$WORK/no-lang/lang/node" ]

run broken-zip STUB_DEVELOP=broken.zip -- "$WORK/broken-zip/lang"
check broken-zip "fails" failed broken-zip
check broken-zip "names unzip" says broken-zip "unzip of evoal-lang.zip failed with exit code"
check broken-zip "prints nothing" prints_nothing broken-zip

run missing-zip STUB_DEVELOP= -- "$WORK/missing-zip/lang"
check missing-zip "fails" failed missing-zip
check missing-zip "names the upload of develop" says missing-zip "If it is not found (404): evoal:release uploads it on every push to develop"
check missing-zip "names GITLAB_TOKEN and --build" says missing-zip "Outside CI, set GITLAB_TOKEN if it needs authentication, or build evoal-lang with --build."
check missing-zip "prints nothing" prints_nothing missing-zip

run node-fails STUB_NODE_FAILS=1 -- "$WORK/node-fails/lang"
check node-fails "fails" failed node-fails
check node-fails "names ci/download-node.sh" says node-fails "The download of Node.js for linux-x86_64 failed (ci/download-node.sh)"
check node-fails "prints nothing" prints_nothing node-fails
check node-fails "downloads no zip" [ "$(grep -c -F "$DEVELOP_URL" "$WORK/node-fails/log" || true)" = "0" ]

run redirect CI_JOB_TOKEN="$TOKEN" STUB_REDIRECT=1 -- "$WORK/redirect/lang"
check redirect "succeeds" succeeded redirect
check redirect "sends the token to the registry only, not to the host of the redirect" [ "$(grep ' header=' "$WORK/redirect/log")" = "$DEVELOP_URL header=JOB-TOKEN: $TOKEN
https://storage.example/${DEVELOP_URL#https://gitlab.example/} header=none" ]
check redirect "evoal-lang of the zip of develop" lang_from redirect develop
check redirect "does not print the token" token_not_printed redirect

run node-does-not-run STUB_NODE_EXIT=126 -- "$WORK/node-does-not-run/lang"
check node-does-not-run "succeeds" succeeded node-does-not-run
check node-does-not-run "says that the version is not known" says node-does-not-run "Node.js: version not known, as node --version does not run on this machine"
check node-does-not-run "prints only the folder" prints_only node-does-not-run "$WORK/node-does-not-run/lang"

# the build in Docker
run build -- --build "$WORK/build/lang"
check build "succeeds" succeeded build
check build "prints only the folder" prints_only build "$WORK/build/lang"
check build "evoal-lang of the build" lang_from build build
check build "Node.js of ci/download-node.sh" node_from build linux-x86_64
check build "requests no zip" [ "$(grep -c ' header=' "$WORK/build/log" || true)" = "0" ]
check build "builds in node:26-bookworm in the repository" grep -q -F -- "docker run --rm -e HOME=/tmp -e OWNER_USER=$(id -u) -e OWNER_GROUP=$(id -g) -v $WORK/repository:/repo -v " "$WORK/build/log"
check build "runs npm as the current user" grep -q -F -- 'exec setpriv --reuid "$OWNER_USER" --regid "$OWNER_GROUP" --clear-groups' "$WORK/build/log"
check build "installs, builds and bundles" grep -q -F -- 'sh -c "npm ci && npm run build && npm run bundle"' "$WORK/build/log"
check build "keeps node_modules/ of the workspace and of its packages in volumes" grep -q -F -- " -v /repo/src/languages-ts/node_modules -v /repo/src/languages-ts/language/node_modules -v /repo/src/languages-ts/models/node_modules -w /repo/src/languages-ts node:26-bookworm " "$WORK/build/log"
check build "creates the folders of the volumes as the current user" [ -O "$WORK/repository/src/languages-ts/language/node_modules" ]
check build "leaves node_modules/ of the machine as it is" [ "$(cat "$WORK/repository/src/languages-ts/node_modules/kept.txt")" = "of the machine" ]
check build "logs the commit" says build "evoal-lang of the commit fedcba9876543210fedcba9876543210fedcba98"
check build "keeps no evoal-develop.txt" no_state build
check build "logs the version of Node.js" says build "Node.js: v26.0.0-linux-x86_64 (node --version)"

run build-changes STUB_CHANGES=1 -- --build "$WORK/build-changes/lang"
check build-changes "succeeds" succeeded build-changes
check build-changes "names the uncommitted changes" says build-changes "evoal-lang of the commit fedcba9876543210fedcba9876543210fedcba98 with the uncommitted changes of src/languages-ts, the .ecore files or the memory model schemas"

run build-fails STUB_DOCKER_FAILS=1 -- --build "$WORK/build-fails/lang"
check build-fails "fails" failed build-fails
check build-fails "names the build" says build-fails "The build of src/languages-ts failed"
check build-fails "prints nothing" prints_nothing build-fails

# --platform: the Node.js of another platform, e.g. for a container
run target STUB_UNAME_S=Darwin STUB_UNAME_M=arm64 -- --platform linux-x86_64 "$WORK/target/lang"
check target "succeeds" succeeded target
check target "prints only the folder" prints_only target "$WORK/target/lang"
check target "asks ci/download-node.sh for the platform of the option" grep -q -E '^download-node.sh .*/node-downloads linux-x86_64$' "$WORK/target/log"
check target "Node.js of the platform of the option" node_from target linux-x86_64
check target "evoal-lang of the zip of develop" lang_from target develop
check target "does not start the Node.js" says target "Node.js: version not logged, as it is the Node.js of linux-x86_64, not of this machine"
check target "logs no version" does_not_say target "(node --version)"

run target-build-first STUB_UNAME_S=Darwin STUB_UNAME_M=arm64 -- --build --platform linux-x86_64 "$WORK/target-build-first/lang"
check target-build-first "succeeds" succeeded target-build-first
check target-build-first "evoal-lang of the build" lang_from target-build-first build
check target-build-first "Node.js of the platform of the option" node_from target-build-first linux-x86_64

run target-build-last STUB_UNAME_S=Darwin STUB_UNAME_M=arm64 -- --platform linux-arm64 --build "$WORK/target-build-last/lang"
check target-build-last "succeeds" succeeded target-build-last
check target-build-last "evoal-lang of the build" lang_from target-build-last build
check target-build-last "Node.js of the platform of the option" node_from target-build-last linux-arm64

run target-other-machine STUB_UNAME_S=FreeBSD -- --platform linux-x86_64 "$WORK/target-other-machine/lang"
check target-other-machine "succeeds on a machine without a Node.js of EvoAl" succeeded target-other-machine
check target-other-machine "Node.js of the platform of the option" node_from target-other-machine linux-x86_64

run target-of-machine -- --platform linux-x86_64 "$WORK/target-of-machine/lang"
check target-of-machine "succeeds" succeeded target-of-machine
check target-of-machine "logs the version of the Node.js of the machine's platform" says target-of-machine "Node.js: v26.0.0-linux-x86_64 (node --version)"

run unknown-target -- --platform linux-riscv64 "$WORK/unknown-target/lang"
check unknown-target "fails" failed unknown-target
check unknown-target "names the platform and the known ones" says unknown-target "There is no Node.js of EvoAl for the platform linux-riscv64, only for linux-x86_64 linux-arm64 macosx-arm64 macosx-x86_64 windows-x86_64"
check unknown-target "prints nothing" prints_nothing unknown-target
check unknown-target "downloads nothing" [ ! -s "$WORK/unknown-target/log" ]

run missing-target -- --platform
check missing-target "fails" failed missing-target
check missing-target "prints the usage" says missing-target "Usage: "
check missing-target "downloads nothing" [ ! -s "$WORK/missing-target/log" ]

run target-without-folder -- --platform linux-x86_64
check target-without-folder "fails" failed target-without-folder
check target-without-folder "prints the usage" says target-without-folder "Usage: "

mkdir -p "$WORK/relative"
run relative -- sub/lang
check relative "succeeds" succeeded relative
check relative "prints the absolute folder" prints_only relative "$(cd "$WORK/relative/sub/lang" && pwd)"

run no-argument --
check no-argument "fails" failed no-argument
check no-argument "prints the usage" says no-argument "Usage: "
check no-argument "prints nothing" prints_nothing no-argument
check no-argument "downloads nothing" [ ! -s "$WORK/no-argument/log" ]

if [ "$FAILURES" -gt 0 ]; then
    echo "$FAILURES checks of setup-evoal-lang.sh failed" >&2
    exit 1
fi
echo "All checks of setup-evoal-lang.sh work"
