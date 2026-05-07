#!/bin/sh
MAVEN_VERSION=3.9.6
MAVEN_HOME="$HOME/.m2/wrapper/apache-maven-$MAVEN_VERSION"
MVN_CMD="$MAVEN_HOME/bin/mvn"

if [ ! -f "$MVN_CMD" ]; then
  echo "Downloading Apache Maven $MAVEN_VERSION..."
  mkdir -p "$HOME/.m2/wrapper"
  curl -fsSL "https://dlcdn.apache.org/maven/maven-3/$MAVEN_VERSION/binaries/apache-maven-$MAVEN_VERSION-bin.tar.gz" \
    | tar -xz -C "$HOME/.m2/wrapper"
  echo "Maven downloaded."
fi

exec "$MVN_CMD" "$@"
