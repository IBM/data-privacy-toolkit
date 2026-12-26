# Data Privacy Toolkit - Library

This project contains the Java Library at the core of the Data Privacy Toolkit (DPT).
Refer to the [documentation](../docs/README.md) for information about the offered capabilities.

## Requirements

The DPT library requires **Java 21** and is tested against the following distributions on every build:

* Eclipse Temurin 21
* Microsoft Build of OpenJDK 21
* Amazon Corretto 21

It builds using Gradle 8.14.3, with a Gradle wrapper included for convenience.

## Building the project

The library can be built and tested by running:

```bash
./gradlew build
```

This task compiles the project, executes all tests under `/src/test/java`, and produces the final jar in `/build/libs`.

## Using the library

The library is published through JitPack; the
[Java API documentation](../docs/api/README.md#getting-the-library) has the
Gradle and Maven coordinates. To consume a local build from another module of
this repository, run `./gradlew publishToMavenLocal` and depend on the version
defined in `build.gradle`.
