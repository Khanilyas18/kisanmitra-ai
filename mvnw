#!/bin/sh
# Apache Maven Wrapper (only-script distribution)
set -eu

BASE_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROPERTIES_FILE="$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -r "$PROPERTIES_FILE" ]; then
  echo "Cannot read Maven Wrapper properties at $PROPERTIES_FILE" >&2
  exit 1
fi

DISTRIBUTION_URL=$(sed -n 's/^distributionUrl=//p' "$PROPERTIES_FILE" | head -n 1)
if [ -z "$DISTRIBUTION_URL" ]; then
  echo "distributionUrl is missing from $PROPERTIES_FILE" >&2
  exit 1
fi

if [ -n "${MVNW_REPOURL:-}" ]; then
  DISTRIBUTION_URL="${MVNW_REPOURL%/}/org/apache/maven/${DISTRIBUTION_URL#*/org/apache/maven/}"
fi

MAVEN_USER_HOME=${MAVEN_USER_HOME:-"${HOME:?HOME must be set or MAVEN_USER_HOME provided}/.m2"}
ARCHIVE_NAME=${DISTRIBUTION_URL##*/}
DIST_NAME=${ARCHIVE_NAME%.zip}
DIST_NAME=${DIST_NAME%-bin}
MAVEN_HOME="$MAVEN_USER_HOME/wrapper/dists/$DIST_NAME"
MAVEN_COMMAND="$MAVEN_HOME/bin/mvn"

if [ ! -x "$MAVEN_COMMAND" ]; then
  command -v unzip >/dev/null 2>&1 || {
    echo "The Maven Wrapper needs unzip to install Maven." >&2
    exit 1
  }

  TEMP_ARCHIVE=$(mktemp "${TMPDIR:-/tmp}/maven-wrapper.XXXXXX.zip")
  TEMP_DIRECTORY=$(mktemp -d "${TMPDIR:-/tmp}/maven-wrapper.XXXXXX")
  cleanup() {
    rm -f "$TEMP_ARCHIVE"
    rm -rf "$TEMP_DIRECTORY"
  }
  trap cleanup EXIT INT TERM

  echo "Downloading Maven from $DISTRIBUTION_URL" >&2
  if command -v curl >/dev/null 2>&1; then
    curl --fail --location --retry 3 --output "$TEMP_ARCHIVE" "$DISTRIBUTION_URL"
  elif command -v wget >/dev/null 2>&1; then
    wget --output-document="$TEMP_ARCHIVE" "$DISTRIBUTION_URL"
  else
    echo "The Maven Wrapper needs curl or wget to download Maven." >&2
    exit 1
  fi

  unzip -q "$TEMP_ARCHIVE" -d "$TEMP_DIRECTORY"
  EXTRACTED_HOME="$TEMP_DIRECTORY/$DIST_NAME"
  if [ ! -x "$EXTRACTED_HOME/bin/mvn" ]; then
    echo "Downloaded Maven distribution was invalid." >&2
    exit 1
  fi

  mkdir -p "$(dirname "$MAVEN_HOME")"
  rm -rf "$MAVEN_HOME"
  mv "$EXTRACTED_HOME" "$MAVEN_HOME"
fi

exec "$MAVEN_COMMAND" "$@"
