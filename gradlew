#!/usr/bin/env sh
set -eu

DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
APP_HOME="$DIR"
JAR_PATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$JAR_PATH" ]; then
  echo "Error: Could not find $JAR_PATH" >&2
  exit 1
fi

exec java -Xmx1536m -jar "$JAR_PATH" "$@"
