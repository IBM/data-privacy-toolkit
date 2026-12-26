[Documentation](../README.md) › Spark wrappers

# Data Privacy Toolkit Spark wrappers

The Spark module wraps the toolkit's tasks as Spark jobs, so they run at scale
on a cluster:

| Functionality                                       |
|-----------------------------------------------------|
| [Identification](identification.md)                 |
| [Masking](masking.md)                               |
| [Vulnerability](vulnerability.md)                   |
| [Risk estimation](risk-estimation.md)               |
| [Anonymization](anonymization.md)                   |
| [Transaction uniqueness](transaction-uniqueness.md) |

## Requirements

* **Java 21**
* **Apache Spark 4.x** with Scala 2.13 (`spark_version` in the
  [build file](https://github.com/IBM/data-privacy-toolkit/blob/main/spark/build.gradle))
* Gradle, with the wrapper included in the module

## Building

The library has to be built first, because the wrappers read it from the local
Maven repository:

```bash
cd library && ./gradlew publishToMavenLocal
cd ../spark && ./gradlew build
```

`./gradlew shadowJar` produces the jar to hand to a cluster:
`data-privacy-toolkit-spark-$VERSION-all.jar`. It bundles the wrappers together
with every dependency of the toolkit, but not Spark itself, which the cluster
provides: no artifact repository needs to be reachable from the workers.

## Running on a cluster

The generic driver reads a task configuration — in JSON or YAML — and executes
the task it describes:

```bash
spark-submit \
  --class com.ibm.research.drl.dpt.spark.DPTSparkDriver \
  data-privacy-toolkit-spark-$VERSION-all.jar \
  -i input.csv \
  -c masking.json \
  -o output.csv
```

where `-i` is the input, `-o` the output and `-c` the configuration file. For
the masking task, the configuration looks like this:

```json
{
  "task": "Masking",
  "inputOptions": {
    "referenceType": "File",
    "datasourceURL": "input.csv",
    "format": "CSV",
    "options": { "hasHeader": false, "fieldDelimiter": ",", "quoteChar": "\"", "trimFields": false }
  },
  "outputOptions": {
    "referenceType": "File",
    "datasourceURL": "output.csv",
    "format": "CSV",
    "options": { "hasHeader": false, "fieldDelimiter": ",", "quoteChar": "\"", "trimFields": false }
  },
  "taskOptions": {
    "toBeMasked": {
      "email": { "providerType": "EMAIL", "targetPath": "email" }
    },
    "maskingProviders": "",
    "maskingProvidersConfig": { "_fields": {}, "_defaults": {} }
  }
}
```

Every task also has a dedicated executor with its own command line, documented
in the pages above. Working configurations for all the tasks are in the
[test resources](https://github.com/IBM/data-privacy-toolkit/tree/main/spark/src/test/resources)
of the module, next to the tests that use them.
