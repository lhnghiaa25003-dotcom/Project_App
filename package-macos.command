#!/bin/zsh
set -e
cd -- "$(dirname -- "$0")"
./build.command
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
mkdir -p target/package dist
cp target/nova-smart-1.0.0.jar target/package/
cp lib/*.jar target/package/
nova_package_dir="$(mktemp -d "${TMPDIR:-/tmp}/nova-package.XXXXXX")"
trap 'rm -rf "$nova_package_dir"' EXIT
# Stage outside cloud-synced folders so Finder metadata cannot interfere with code signing.
"$JAVA_HOME/bin/jpackage" --type app-image --input target/package --dest "$nova_package_dir" --name 'NOVA Smart' --app-version 1.0.0 --vendor 'NOVA Retail' --main-jar nova-smart-1.0.0.jar --main-class com.nova.smart.Launcher --java-options '-Dnova.packaged=true' --java-options '-Duser.timezone=Asia/Ho_Chi_Minh' --add-modules java.base,java.desktop,java.logging,java.naming,java.sql,java.xml,java.management,java.scripting,java.security.jgss,jdk.unsupported,jdk.crypto.ec,jdk.localedata,java.prefs,jdk.charsets,jdk.xml.dom
"$JAVA_HOME/bin/jpackage" --type dmg --app-image "$nova_package_dir/NOVA Smart.app" --dest dist --name 'NOVA Smart' --app-version 1.0.0
if [ -d 'dist/NOVA Smart.app' ]; then
  mv 'dist/NOVA Smart.app' "dist/NOVA Smart-previous-$(date +%Y%m%d%H%M%S).app"
fi
ditto --noextattr "$nova_package_dir/NOVA Smart.app" 'dist/NOVA Smart.app'
