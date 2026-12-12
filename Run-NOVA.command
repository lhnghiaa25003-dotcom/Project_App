#!/bin/zsh
set -e
nova_project="$(cd -- "$(dirname -- "$0")" && pwd)"
cd "$nova_project"
nova_java="$(/usr/libexec/java_home -v 21)/bin/java"
exec "$nova_java" -Duser.timezone=Asia/Ho_Chi_Minh -Dnova.home="$nova_project" -Djavafx.cachedir="$nova_project/data/javafx-cache" -cp 'target/nova-smart-1.0.0.jar:lib/*' com.nova.smart.Launcher
