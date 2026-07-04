#!/bin/bash


BUILD_DIR="build"
CLASSES_DIR="$BUILD_DIR/classes"
MANIFEST_FILE="manifest.txt"
JAR_NAME="implementor.jar"
ARTIFACTS_DIR="java-advanced-2026/artifacts"
LIB_DIR="java-advanced-2026/lib"
SOURCE_DIR="java-advanced/java-solutions/info/kgeorgiy/ja/kamaletdinov/implementor"

rm -rf "$BUILD_DIR"

mkdir -p "$CLASSES_DIR"

javac -cp "$ARTIFACTS_DIR/*:$LIB_DIR/*" \
     -d "$CLASSES_DIR" \
     "$SOURCE_DIR"/*.java

echo "Main-Class: info.kgeorgiy.ja.kamaletdinov.implementor.Implementor" > "$MANIFEST_FILE"

jar cfm "$JAR_NAME" "$MANIFEST_FILE" -C "$CLASSES_DIR" info/kgeorgiy/ja/kamaletdinov/implementor/

rm -f "$MANIFEST_FILE"
rm -rf "$BUILD_DIR"

echo "JAR created: $JAR_NAME"