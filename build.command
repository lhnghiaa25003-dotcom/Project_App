#!/bin/zsh
set -e
cd -- "$(dirname -- "$0")"
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
if command -v mvn >/dev/null 2>&1; then
  nova_maven="$(command -v mvn)"
else
  nova_maven='/Applications/Apache NetBeans.app/Contents/Resources/netbeans/java/maven/bin/mvn'
fi
"$nova_maven" clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=lib
