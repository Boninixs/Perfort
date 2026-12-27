#!/bin/bash
# Builds the tracer jar (Java 8 bytecode, works on every supported JDK).
# Usage, inside the perfort container: tracer/build.sh <output.jar>
# Only tracer/src/agent/MethodTimingAspect.java is in the repository: the classes
# without a source there (Recorder, Database, Call) are taken from BASE_JAR, the
# tracer jar as it was before the multi-prefix change.
set -e
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$(realpath -m "${1:?output jar}")"
jdk="${BUILD_JDK:-/usr/lib/jvm/java-11-openjdk-amd64}"
base="${BASE_JAR:-$root/tracer/base/PerfoRTTracer-1-before-multiprefix.jar}"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
(cd "$tmp" && "$jdk/bin/jar" xf "$base" && rm -rf META-INF)
# -g: AspectJ needs the parameter names of the advices
"$jdk/bin/javac" -g --release 8 -Xlint:-options -cp "$root/aspectjrt-1.9.22.1.jar:$tmp" -d "$tmp" "$root"/tracer/src/agent/*.java
cp -r "$root/tracer/src/META-INF" "$tmp/"
"$jdk/bin/jar" cf "$out" -C "$tmp" .
