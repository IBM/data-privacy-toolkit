# IBM Data Privacy Toolkit — Documentation

The IBM Data Privacy Toolkit (DPT) identifies the types of the fields of a data
set, masks and anonymizes them, and measures the privacy risk and the utility
loss of the result. The same functionality is available in four forms:

| Form | What you get | Documentation |
|---|---|---|
| [Java library](https://github.com/IBM/data-privacy-toolkit/tree/main/library) | a Java 21 library | [Java API](api/README.md) |
| [Command line toolkit](https://github.com/IBM/data-privacy-toolkit/tree/main/docker) | a self-contained jar, and a container image published to [quay.io](https://quay.io/repository/data_privacy_toolkit/cli) | [Toolkit](toolkit/README.md) |
| [REST service and web UI](rest/README.md) | the toolkit exposed over HTTP, with a demonstration web UI | [REST service and web UI](rest/README.md) |
| [Spark wrappers](spark/README.md) | the toolkit's tasks as Spark jobs | [Spark](spark/README.md) |

The REST service and its web UI are example code, not a product: [their
page](rest/README.md) says what that means before anything is run.

The source of every module, its build instructions and its tests live in the
[repository](https://github.com/IBM/data-privacy-toolkit). For the tasks that
take a configuration file, the configuration files used by the tests are the
most current examples: see the test resources of the
[toolkit](https://github.com/IBM/data-privacy-toolkit/tree/main/docker/src/test/resources)
and of the [Spark wrappers](https://github.com/IBM/data-privacy-toolkit/tree/main/spark/src/test/resources).
