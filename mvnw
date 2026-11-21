#!/usr/bin/env sh
set -eu
MAVEN_VERSION=3.9.9
MAVEN_BASE="${MAVEN_USER_HOME:-${HOME}/.m2}/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MAVEN_HOME="${MAVEN_BASE}/apache-maven-${MAVEN_VERSION}"
if [ ! -x "${MAVEN_HOME}/bin/mvn" ]; then
  mkdir -p "${MAVEN_BASE}"
  ARCHIVE="${MAVEN_BASE}/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
  curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" -o "${ARCHIVE}"
  tar -xzf "${ARCHIVE}" -C "${MAVEN_BASE}"
  rm -f "${ARCHIVE}"
fi
exec "${MAVEN_HOME}/bin/mvn" "$@"

