#!/usr/bin/env bash
LOGBACK_FILE="conf/logback.xml"
ASSEMBLY_JAR="lib/PublicEvents-assembly-0.0.1.jar"
JAVA_OPTS="-server -XX:+UseNUMA -XX:+UseCondCardMark -XX:-UseBiasedLocking -Xms128M -Xmx128M -Xss1M -XX:+UseParallelGC -Dfile.encoding=UTF-8"
COMMAND="$JAVA_OPTS $CONFIG -Dlogback.configurationFile=$LOGBACK_FILE -jar $ASSEMBLY_JAR 0.0.0.0 $PORT"
java $COMMAND