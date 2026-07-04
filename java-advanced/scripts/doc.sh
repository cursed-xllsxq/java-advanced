#!/bin/bash

ARTIFACTS_DIR="java-advanced-2026/artifacts"
SOLUTIONS_DIR="java-advanced/java-solutions"
MODULES_DIR="java-advanced-2026/modules"

JAVADOC_DIR="javadoc"
CP="${ARTIFACTS_DIR}/info.kgeorgiy.java.advanced.implementor.jar:${ARTIFACTS_DIR}/info.kgeorgiy.java.advanced.streams.jar:${ARTIFACTS_DIR}/info.kgeorgiy.java.advanced.implementor.tools.jar"
FILES="${SOLUTIONS_DIR}/info/kgeorgiy/ja/kamaletdinov/implementor/Compiler.java ${SOLUTIONS_DIR}/info/kgeorgiy/ja/kamaletdinov/implementor/Implementor.java ${SOLUTIONS_DIR}/info/kgeorgiy/ja/kamaletdinov/implementor/CompilerException.java ${MODULES_DIR}/info.kgeorgiy.java.advanced.implementor/info/kgeorgiy/java/advanced/implementor/Impler.java ${MODULES_DIR}/info.kgeorgiy.java.advanced.implementor.tools/info/kgeorgiy/java/advanced/implementor/tools/JarImpler.java ${MODULES_DIR}/info.kgeorgiy.java.advanced.implementor/info/kgeorgiy/java/advanced/implementor/ImplerException.java"

javadoc -d $JAVADOC_DIR \
        -cp $CP \
        $FILES \
        -private

echo "Documentation generated in javadoc"