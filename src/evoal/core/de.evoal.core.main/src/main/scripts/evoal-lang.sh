#!/usr/bin/env bash

# Checks a configuration with the files that it imports, or exports their models, with the
#   modules and plugins of this installation, e.g. evoal-lang.sh check search.ol
#   (evoal-lang.sh --help prints how it is called). It starts evoal-lang
#   (language-server/evoal-lang.cjs) with the Node.js of the installation (node/bin/node,
#   node.exe on Windows) and the installation as --home. A --home of its own arguments wins.
#   The exit codes are those of evoal-lang: 0 without errors, 1 with errors in the files,
#   2 for wrong arguments or a failure, and 2 as well if the installation has no Node.js or
#   no evoal-lang, e.g. a release that ci/create-release.sh assembled without
#   --with-language-server, or if the Node.js of the installation does not start on this
#   system, e.g. the package of another platform.

if [ -z ${EVOAL_HOME+x} ]; then
  EVOAL_HOME=$( cd -- "$(dirname "$0")/../" >/dev/null 2>&1 ; pwd -P )
fi

NODE="$EVOAL_HOME/node/bin/node"
if [ -f "$NODE.exe" ]; then
  NODE="$NODE.exe"
fi
TOOL="$EVOAL_HOME/language-server/evoal-lang.cjs"

if [ ! -f "$NODE" ] || [ ! -f "$TOOL" ]; then
  echo "evoal-lang.sh: The installation $EVOAL_HOME has no Node.js (node/bin/) or no evoal-lang (language-server/evoal-lang.cjs)." >&2
  exit 2
fi

if ! "$NODE" --version >/dev/null 2>&1; then
  echo "evoal-lang.sh: The Node.js of the installation ($NODE) does not run on this system. Use the package of your platform (linux-x86_64, linux-arm64, macosx-arm64, macosx-x86_64 or windows-x86_64). On Linux, Node.js needs the library libatomic1 (e.g. apt-get install libatomic1)." >&2
  exit 2
fi

exec "$NODE" "$TOOL" --home "$EVOAL_HOME" "$@"
