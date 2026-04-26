#!/bin/sh

APP_HOME=$(cd "$(dirname "$0")" && pwd -P)
JAVA_EXE="${JAVA_HOME:-}/bin/java"

if [ -z "$JAVA_HOME" ]; then
  JAVA_EXE=java
fi

exec "$JAVA_EXE" -Xmx64m -Xms64m -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
