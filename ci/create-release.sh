#!/bin/sh

# Assembles the release in the folder evoal.
#
# Usage: ci/create-release.sh [--with-language-server] [--with-node]
#   --with-language-server  adds the bundled language server and evoal-lang of
#                           src/languages-ts as language-server/: main.cjs,
#                           evoal-lang.cjs, the licence files of their npm packages
#                           (licenses/) and their SBOM (sbom.json), which
#                           `npm run bundle` writes, and the licence and the SBOM of
#                           Node.js as node/LICENSE and node/sbom.json, which
#                           `ci/download-node.sh node-downloads` writes.
#                           ci/create-and-upload-release.sh adds the executable of
#                           Node.js for each platform. Fails without these files.
#                           evoal:release passes it. Without it the release has
#                           no server, no evoal-lang and no Node.js and can run
#                           no configuration, since a run reads its configuration
#                           through evoal-lang.
#   --with-node             implies --with-language-server and also adds the
#                           executable of Node.js of the platform that the script
#                           runs on as node/bin/node, from the same downloads, so
#                           that the release runs here. The profile regressions of
#                           de.evoal.releng.regressions passes it. Linux on
#                           aarch64 gets the Node.js of linux-arm64.
#   The licences and credits of the release (NOTICE, sbom.json, licenses/) cover
#   the npm packages and Node.js if the release has them.

WITH_LANGUAGE_SERVER=false
WITH_NODE=false
for ARGUMENT in "$@"; do
  case "$ARGUMENT" in
    --with-language-server) WITH_LANGUAGE_SERVER=true ;;
    --with-node) WITH_LANGUAGE_SERVER=true; WITH_NODE=true ;;
    *) echo "Usage: $0 [--with-language-server] [--with-node]"; exit 1 ;;
  esac
done
LANGUAGE_SERVER=src/languages-ts/language-node/out/language-server
LANGUAGE_SERVER_SBOM=src/languages-ts/language-node/out/language-server.cdx.json
NODE_DOWNLOADS=node-downloads

# optimisation.ea
RELEASE_PLUGINS="core.arff optimisation.api optimisation.cma_es optimisation.ea optimisation.gp optimisation.local_search optimisation.pso optimisation.random_search generator.main surrogate.api surrogate.adaption surrogate.simple surrogate.smile surrogate.knn"
EVOAL_HOME=evoal
PROJECT_HOME=src/evoal/

# clear old build
rm -rf "$EVOAL_HOME"
mkdir -p "$EVOAL_HOME/bin"
mkdir -p "$EVOAL_HOME/definitions"
mkdir -p "$EVOAL_HOME/examples"
mkdir -p "$EVOAL_HOME/plugins"

###############################################################################
###############################################################################
### create evoal release
echo "Copying binary files ..."
echo "    ... Eclipse Update Site"
cp src/languages/de.evoal.languages.releng.site/target/de.evoal.languages.releng.site-*.zip "$EVOAL_HOME/eclipse-update-site.zip"

echo "    ... core.main"
cp -r "$PROJECT_HOME/core/de.evoal.core.main/target/core.main" "$EVOAL_HOME/modules"

for NAME in $RELEASE_PLUGINS; do
  echo "    ... plugin $NAME"
  cp -r "$PROJECT_HOME/plugins/de.evoal.$NAME/target/$NAME" "$EVOAL_HOME/plugins/$NAME"
done

###############################################################################
###############################################################################
### copy options
echo "Copying options ..."
if [ -e "$PROJECT_HOME/core/de.evoal.core.main/src/main/options" ]; then
  echo "    ... core.main"

  for FILE in $PROJECT_HOME/core/de.evoal.core.main/src/main/options/*; do
    cp $FILE "$EVOAL_HOME/modules"
  done
fi

for NAME in $RELEASE_PLUGINS; do
    if [ -e "$PROJECT_HOME/plugins/de.evoal.$NAME/src/main/options" ]; then
      echo "    ... plugin $NAME"

      for FILE in $PROJECT_HOME/plugins/de.evoal.$NAME/src/main/options/*; do
        cp $FILE "$EVOAL_HOME/plugins/$NAME"
      done
    fi
done

###############################################################################
###############################################################################
### copy scripts
echo "Copying scripts ..."
if [ -e "$PROJECT_HOME/core/de.evoal.core.main/src/main/scripts" ]; then
  echo "    ... core.main"
  for SCRIPT in $PROJECT_HOME/core/de.evoal.core.main/src/main/scripts/*; do
    cp $SCRIPT "$EVOAL_HOME/bin/`basename $SCRIPT`"
  done
fi

for NAME in $RELEASE_PLUGINS; do
    if [ -e "$PROJECT_HOME/plugins/de.evoal.$NAME/src/main/scripts" ]; then
      echo "    ... plugin $NAME"

      for SCRIPT in $PROJECT_HOME/plugins/de.evoal.$NAME/src/main/scripts/*; do
        cp $SCRIPT "$EVOAL_HOME/bin/`basename $SCRIPT`"
      done
    fi
done

# the scripts are run by name (bin/ is on the PATH in the runtime image), paths.env is
#   sourced and stays a plain file
chmod 755 "$EVOAL_HOME"/bin/*.sh

###############################################################################
###############################################################################
### copy definitions
echo "Copying definitions ..."
PLUGIN_BASE="$PROJECT_HOME/core/de.evoal.core.main/src/main/resources"
if [ -e $PLUGIN_BASE ]; then
  DEFINITION_FILES=`cd $PLUGIN_BASE && find . -name "*dl"`
  
  echo "    ... core.main"
  for DF in $DEFINITION_FILES; do
    mkdir -p $EVOAL_HOME/definitions/`dirname "$DF"`
    cp $PLUGIN_BASE/$DF "$EVOAL_HOME/definitions/$DF"
  done
fi

for NAME in $RELEASE_PLUGINS; do
    PLUGIN_BASE="$PROJECT_HOME/plugins/de.evoal.$NAME/src/main/resources"
    if [ -e $PLUGIN_BASE ]; then
      echo "    ... plugin $NAME"

      DEFINITION_FILES=`cd $PLUGIN_BASE && find . -name "*dl"`

      for DF in $DEFINITION_FILES; do
        mkdir -p $EVOAL_HOME/definitions/`dirname "$DF"`
        cp $PLUGIN_BASE/$DF "$EVOAL_HOME/definitions/$DF"
      done
    fi
done

###############################################################################
###############################################################################
### copy examples
echo "Copying examples ..."
if [ -e "$PROJECT_HOME/core/de.evoal.core.main/src/main/examples" ]; then
  echo "     ... core.main"

  for SCRIPT in $PROJECT_HOME/core/de.evoal.core.main/src/main/examples/*; do
    cp -r $SCRIPT "$EVOAL_HOME/examples/`basename $SCRIPT`"
  done
fi

for NAME in $RELEASE_PLUGINS; do
    if [ -e "$PROJECT_HOME/plugins/de.evoal.$NAME/src/main/examples" ]; then
     echo "     ... plugin $NAME"

      for SCRIPT in $PROJECT_HOME/plugins/de.evoal.$NAME/src/main/examples/*; do
        cp -r $SCRIPT "$EVOAL_HOME/examples/`basename $SCRIPT`"
      done
    fi
done

# the references of the examples (expected/) and their regression settings are not part of the release
rm -rf "$EVOAL_HOME"/examples/*/expected
rm -f "$EVOAL_HOME"/examples/*/regression.properties

###############################################################################
###############################################################################
### copy the language server, evoal-lang and the licence and SBOM of Node.js
if [ "$WITH_LANGUAGE_SERVER" = "true" ]; then
  echo "Copying the language server, evoal-lang and Node.js ..."
  if [ ! -f "$LANGUAGE_SERVER/main.cjs" ] || [ ! -f "$LANGUAGE_SERVER/evoal-lang.cjs" ] || [ ! -f "$LANGUAGE_SERVER_SBOM" ]; then
    echo "The language server $LANGUAGE_SERVER/main.cjs, evoal-lang $LANGUAGE_SERVER/evoal-lang.cjs or their SBOM $LANGUAGE_SERVER_SBOM is missing: run npm run bundle in src/languages-ts first."
    exit 1
  fi
  # the release has one licence of Node.js for all platforms. It comes from the first downloaded platform
  #   in this order, without carriage returns (the licence for Windows has CRLF line ends), and every other
  #   licence in the downloads has to be the same apart from the line ends: download-node.sh compares only
  #   the platforms of one call, so the folder of a platform from an earlier call may hold another version
  NODE_LICENSE=""
  for LICENSE_PLATFORM in linux-x86_64 linux-arm64 macosx-arm64 macosx-x86_64 windows-x86_64; do
    if [ -f "$NODE_DOWNLOADS/$LICENSE_PLATFORM/LICENSE" ]; then
      NODE_LICENSE="$NODE_DOWNLOADS/$LICENSE_PLATFORM/LICENSE"
      break
    fi
  done
  if [ -z "$NODE_LICENSE" ]; then
    echo "The licence of Node.js is missing: no platform in $NODE_DOWNLOADS has <platform>/LICENSE. Run ci/download-node.sh $NODE_DOWNLOADS first."
    exit 1
  fi
  if [ ! -f "$NODE_DOWNLOADS/sbom.json" ]; then
    echo "The SBOM of Node.js $NODE_DOWNLOADS/sbom.json is missing: run ci/download-node.sh $NODE_DOWNLOADS first."
    exit 1
  fi
  cp -r "$LANGUAGE_SERVER" "$EVOAL_HOME/language-server"
  cp "$LANGUAGE_SERVER_SBOM" "$EVOAL_HOME/language-server/sbom.json"
  mkdir -p "$EVOAL_HOME/node"
  tr -d '\r' < "$NODE_LICENSE" > "$EVOAL_HOME/node/LICENSE"
  for OTHER_LICENSE in "$NODE_DOWNLOADS"/*/LICENSE; do
    if [ -f "$OTHER_LICENSE" ] && ! tr -d '\r' < "$OTHER_LICENSE" | cmp -s - "$EVOAL_HOME/node/LICENSE"; then
      echo "The licence of Node.js $OTHER_LICENSE differs from $NODE_LICENSE in more than the line ends, but the release has one for all platforms. Delete the platforms of $NODE_DOWNLOADS that come from an earlier version and run ci/download-node.sh $NODE_DOWNLOADS again."
      exit 1
    fi
  done
  cp "$NODE_DOWNLOADS/sbom.json" "$EVOAL_HOME/node/sbom.json"

  if [ "$WITH_NODE" = "true" ]; then
    # the platforms of ci/download-node.sh
    case "$(uname -s)-$(uname -m)" in
      Linux-x86_64) PLATFORM=linux-x86_64 ;;
      Linux-aarch64|Linux-arm64) PLATFORM=linux-arm64 ;;
      Darwin-arm64) PLATFORM=macosx-arm64 ;;
      Darwin-x86_64) PLATFORM=macosx-x86_64 ;;
      MINGW*-x86_64|MSYS*-x86_64|CYGWIN*-x86_64) PLATFORM=windows-x86_64 ;;
      *) echo "There is no Node.js of the packages for $(uname -s) on $(uname -m)."; exit 1 ;;
    esac
    if [ ! -d "$NODE_DOWNLOADS/$PLATFORM/bin" ]; then
      echo "The Node.js for $PLATFORM ($NODE_DOWNLOADS/$PLATFORM/bin) is missing: run ci/download-node.sh $NODE_DOWNLOADS $PLATFORM first."
      exit 1
    fi
    echo "Copying Node.js for $PLATFORM ..."
    cp -r "$NODE_DOWNLOADS/$PLATFORM/bin" "$EVOAL_HOME/node/bin"
  fi
else
  echo "Leaving out the language server, evoal-lang and Node.js (no --with-language-server)."
fi

###############################################################################
###############################################################################
### licences and credits
echo "Writing licences and credits ..."
cp LICENSE.md CITATION.cff "$EVOAL_HOME"

# licenses/, NOTICE and sbom.json from the credits of the jars in the release, the
#   npm packages of the language server and evoal-lang and Node.js
ABSOLUTE_EVOAL_HOME=$( cd -- "$EVOAL_HOME" >/dev/null 2>&1 ; pwd -P )
if ! EVOAL_HOME="$ABSOLUTE_EVOAL_HOME" bash "$ABSOLUTE_EVOAL_HOME/bin/evoal-credits.sh" release-files "$ABSOLUTE_EVOAL_HOME"; then
  echo "Failed to write the licences and credits of the release."
  exit 1
fi

