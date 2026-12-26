[Documentation](../README.md) › Java API

# Data Privacy Toolkit Java API

**DPT** is a Java library that exposes functionality to perform:
* [Semantic data-type identification](identification.md)
* [Masking (including redaction)](masking.md)
* [Anonymization](anonymization.md)
* [Vulnerability detection](vulnerability.md)

**DPT** supports [localization](localization.md) and various data formats including popular formats in the medical domain like [HL7](hl7.md) and [FHIR](fhir.md).

## Getting the library

The library requires **Java 21** and is available through
[JitPack](https://jitpack.io), which builds it on demand from the repository:
no publishing infrastructure or account is involved on your side. Versions
follow the git tags (`v7.0.0`, `v7.0.1`, …), and the latest `main` is available
as `main-SNAPSHOT`.

**Gradle** (`build.gradle`):

```groovy
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.IBM:data-privacy-toolkit:v7.0.1'
}
```

**Maven** (`pom.xml`):

```xml
<repositories>
    <repository>
        <id>jitpack</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.IBM</groupId>
        <artifactId>data-privacy-toolkit</artifactId>
        <version>v7.0.1</version>
    </dependency>
</repositories>
```

All the library's own dependencies come from Maven Central, so only JitPack
has to be added as a repository. Gradle caches snapshots: run with
`--refresh-dependencies` to pick up a newer `main-SNAPSHOT` build.

To work on the library itself, or to consume a local build from another
module, `./gradlew publishToMavenLocal` publishes it to the local Maven
repository.

## Where to start

[Masking a single value](masking.md#single) needs no configuration file and
shows the three objects everything else builds on: a
`ConfigurationManager`, a `MaskingProviderFactory`, and the
`MaskingProvider` it hands out. From there:

- [Masking named fields](masking.md#named) shows how to mask a whole record
  once the types are known;
- [Loading your own masking configuration](masking.md#ownconf) shows the
  configuration file and its structure;
- [Identification](identification.md) shows how the types are detected from
  the data when they are not known;
- [Vulnerability detection](vulnerability.md) and
  [anonymization](anonymization.md) cover the risk assessment and the
  generalization of the quasi-identifiers.
