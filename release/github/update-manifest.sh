#!/usr/bin/env bash
# Writes the update manifest of a release, update.properties, to standard
# output: the release's version, the address of its release page, and the
# name and SHA-256 of each installer found in a directory. The Simulator's
# update check (gh #952) reads this file from the latest release; see the
# section "The update manifest" of release/README.md.
#
# Usage: update-manifest.sh <version> <page url> <installer dir> > <file>
#
# A client of version N has to read the manifests of every later release, so
# the format only ever grows: keys are never removed or given another
# meaning. Each installer is keyed by platform and type, so that the client
# never has to know how the assets are named:
#   installer.<os>-<arch>.<type>         the asset name
#   installer.<os>-<arch>.<type>.sha256  its SHA-256, lower-case hex
# with <os> one of windows, macos, linux, <arch> one of x64, aarch64, and
# <type> the file type (msi, dmg, deb, rpm). Files of the directory that are
# not installers of this version are left out.

set -euo pipefail

USAGE="usage: update-manifest.sh <version> <page url> <installer dir>"
VERSION=${1:?$USAGE}
PAGE=${2:?$USAGE}
DIR=${3:?$USAGE}
VERSION_UNDERSCORED=${VERSION//./_}

echo "# GROOVE update manifest; see release/README.md"
echo "format=1"
echo "version=$VERSION"
echo "page=$PAGE"
for f in "$DIR"/*; do
    name=$(basename "$f")
    if [[ $name =~ ^groove-${VERSION_UNDERSCORED}-(windows|macos|linux)-([a-z0-9_]+)\.(msi|dmg|deb|rpm)$ ]]; then
        key="installer.${BASH_REMATCH[1]}-${BASH_REMATCH[2]}.${BASH_REMATCH[3]}"
        # from standard input: given a path with a backslash, sha256sum
        # prefixes its output with one
        hash=$(sha256sum < "$f" | cut -d ' ' -f 1)
        echo "$key=$name"
        echo "$key.sha256=$hash"
    fi
done
