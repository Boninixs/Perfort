# PerfoRT runtime image: Go + JDKs + Maven on Ubuntu.
# The JDKs must live in /usr/lib/jvm/java-<N>-openjdk-amd64 (path hardcoded in measurement.go),
# so this image must be built for linux/amd64.
#
# JDKs are Eclipse Temurin tarballs: Ubuntu's openjdk-*-headless packages fail to install
# together in a minimal image (post-install error on /usr/share/binfmts).
FROM ubuntu:22.04

ENV DEBIAN_FRONTEND=noninteractive

RUN apt-get update && apt-get install -y --no-install-recommends \
        git \
        ca-certificates \
        wget \
        procps \
        fontconfig \
    && rm -rf /var/lib/apt/lists/*

# Downloads a tarball and extracts it into the given directory
RUN printf '#!/bin/sh\nset -e\nmkdir -p "$2"\nwget -q "$1" -O /tmp/pkg.tgz\ntar -xzf /tmp/pkg.tgz -C "$2" --strip-components=1\nrm /tmp/pkg.tgz\n' \
        > /usr/local/bin/fetch-tgz && chmod +x /usr/local/bin/fetch-tgz

# JDK 8 and 11: target projects. JDK 17: only provides the `jfr` CLI used by jfr.go.
RUN fetch-tgz https://github.com/adoptium/temurin8-binaries/releases/download/jdk8u432-b06/OpenJDK8U-jdk_x64_linux_hotspot_8u432b06.tar.gz \
        /usr/lib/jvm/java-8-openjdk-amd64 \
    && fetch-tgz https://github.com/adoptium/temurin11-binaries/releases/download/jdk-11.0.25%2B9/OpenJDK11U-jdk_x64_linux_hotspot_11.0.25_9.tar.gz \
        /usr/lib/jvm/java-11-openjdk-amd64 \
    && fetch-tgz https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.13%2B11/OpenJDK17U-jdk_x64_linux_hotspot_17.0.13_11.tar.gz \
        /usr/lib/jvm/java-17-openjdk-amd64 \
    && ln -s /usr/lib/jvm/java-17-openjdk-amd64/bin/jfr /usr/local/bin/jfr

# Maven
ARG MAVEN_VERSION=3.9.9
RUN fetch-tgz https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz /opt/maven \
    && ln -s /opt/maven/bin/mvn /usr/local/bin/mvn

# Go toolchain
ARG GO_VERSION=1.22.12
RUN fetch-tgz https://go.dev/dl/go${GO_VERSION}.linux-amd64.tar.gz /usr/local/go

ENV JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64
ENV PATH=/usr/local/go/bin:/root/go/bin:${JAVA_HOME}/bin:${PATH}
# JaCoCo agent for Maven runs (PerfoRT source is mounted at /perfort)
ENV MAVEN_OPTS="-javaagent:/perfort/jacoco-0.8.6/jacocoagent.jar"

# The PerfoRT checkout is bind-mounted here; git would otherwise refuse to operate on it
RUN git config --global --add safe.directory '*'

WORKDIR /perfort
