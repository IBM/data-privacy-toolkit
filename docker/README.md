# Data Privacy Toolkit - CLI

This project contains the command line interface (CLI) and the corresponding Docker image of the Data Privacy Toolkit (DPT).
Refer to the [documentation](../docs/toolkit/README.md) for the tasks, their configuration and how to run the tool.

## Requirements

The DPT CLI is a Java project requiring **Java 21**, and is tested in the
continuous integration against Eclipse Temurin, Microsoft Build of OpenJDK and
Amazon Corretto. The Gradle wrapper is included, so no Gradle installation is
needed.

## Building the project as self-contained jar

Note that the following instructions need to be executed within the `/docker` subfolder of the repository.

The CLI can be tested by running:

```bash
./gradlew build
```

This gradle task will compile the project, execute all the tests specified in the `/src/test/java` subfolder, and it will create the final jar file in the `/build/libs` subfolder.

Running the following command gradle will create the uberjar, i.e. a jar file that also contains all the dependencies required to run DPT as an application.
```bash
./gradlew shadowJar
```

After having created the uberjar, it can be executed as follows:

```bash
java -jar build/libs/data-privacy-toolkit-cli-${VERSION}-all.jar
```

where `VERSION` is the current version of the project. Refer to the `version` value in `build.gradle` for the current value.

### Note
The process of creating the jar with the dependencies does not pack models that might be required by the free text processing capabilities of the toolkit.
These models are generally released under specific licences and must therefore be independently added to the jar file, or made available to the java VM via classpath.

## Building the project as docker image

After having built the uberjar, it is possible to create a docker image with the following steps:

```bash
docker build -t data-privacy-toolkit:local .
```

where `data-privacy-toolkit` is a name assigned to the final image.
Note that the tag is set to `local` as a convention.
Any tag can be set, as long as the name does not overwrite required existing images.

After that, the DPT docker image can be executed as follows:

```bash
docker run --rm -it data-privacy-toolkit:local
```

## Pulling image from Quay.io

New versions of the DPT docker image are automatically deployed to the image registry [`https://quay.io`](https://quay.io) by the CI/CD pipeline.
Namely, every merge to the `main` branch will cause a new docker image to be available in the registry.
More precisely, the deployment steps of the CI/CD pipeline (see corresponding [workflow](../.github/workflows/deploy-toolkit.yml)) will deploy two tags for the image.
First, it will push an image having tag set to the current GIT commit hash, and then it will tag the same image new `latest`.

The following command allows the retrieval of the image currently labeled as `latest`.

```bash
docker pull quay.io/data_privacy_toolkit/cli
```

To run the image, mount the input, configuration and output folders as described in the [toolkit documentation](../docs/toolkit/README.md#running-the-container-image).
