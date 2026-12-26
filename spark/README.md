# Data Privacy Toolkit - Spark

This project contains Apache Spark wrappers around the core DPT Java library, enabling privacy tasks to be executed at scale in a Spark environment.
Refer to the [documentation](../docs/spark/README.md) for information about the available wrappers.

## Requirements

* **Java 21** (Eclipse Temurin, Microsoft OpenJDK, or Amazon Corretto)
* **Apache Spark 4.x** (Scala 2.13; `spark_version` in [`build.gradle`](build.gradle))
* Gradle 8.14.3, with a Gradle wrapper included for convenience

## Building the project

First, publish the core library to your local Maven cache:

```bash
cd ../library
./gradlew publishToMavenLocal
```

Then build the Spark module:

```bash
cd ../spark
./gradlew build
```

This task compiles the project, runs all tests under `/src/test/java`, and produces the jar in `/build/libs`.

## Available wrappers

The wrappers cover identification, masking, vulnerability detection, risk
estimation, anonymization and transaction uniqueness. The
[Spark documentation](../docs/spark/README.md) describes each task, its
configuration and how to run it on a cluster.

## Notes

`./gradlew shadowJar` produces the jar to hand to a cluster:
`data-privacy-toolkit-spark-$VERSION-all.jar`. It bundles every dependency of the
toolkit but not Spark itself, which is expected to be provided by the cluster
environment.
