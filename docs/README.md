# IBM Data Privacy Toolkit — Documentation

The IBM Data Privacy Toolkit (DPT) identifies the types of the fields of a data
set, masks and anonymizes them, and measures the privacy risk and the utility
loss of the result.

## What the toolkit does

Four capabilities, shared by every form of consumption:

- **Type identification** works out the semantic type of every field — name,
  phone number, e-mail address, ICD code, and thirty more — so that the user
  does not have to. It is extensible: identifiers can be based on regular
  expressions or on dictionaries.
- **Masking** replaces the values of the fields with others that preserve
  utility: a masked credit card number keeps its vendor, a masked city keeps
  its country. Masking is *consistent* — the same input always yields the same
  output, across runs and across fields — and *compound*: related fields are
  masked together, so a masked city still matches its masked country, and a
  masked date still matches the age it implies.
- **Privacy risk assessment** finds the combinations of fields — the
  *quasi-identifiers*, like age plus gender plus ZIP code — that appear too
  rarely in the data set. A combination that appears twice leaves an attacker
  two candidates, not a crowd.
- **Anonymization** generalizes the quasi-identifiers — a ZIP code becomes a
  region, an age becomes an age bracket — until a privacy constraint such as
  *k-anonymity* is satisfied, and reports the information loss of every
  candidate generalization so the trade-off can be chosen explicitly.

## The four forms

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

## Documentation map

### Java API

| Page | What it covers |
|---|---|
| [Identification](api/identification.md) | detecting the semantic type of values and of the fields of a data set |
| [Masking](api/masking.md) | masking single values and named fields, the masking configuration, and the reference of every masking provider |
| [Anonymization](api/anonymization.md) | generalization hierarchies, privacy constraints, and the anonymization algorithms |
| [Vulnerability detection](api/vulnerability.md) | finding the combinations of fields that violate a privacy model |
| [Localization](api/localization.md) | registering localized dictionaries and resource files |
| [HL7](api/hl7.md) | masking HL7 v2 messages |
| [FHIR](api/fhir.md) | masking FHIR resources |
| [Free-text annotation](api/freetext-annotation.md) | annotating documents with the pre-defined entity types |
| [Free-text de-identification API](api/freetext-api.md) | the annotation pipeline, its configuration, and the pluggable annotators |

### Command-line toolkit

| Page | What it covers |
|---|---|
| [Overview](toolkit/README.md) | invoking the jar, the configuration file, and the container image |
| [Identification](toolkit/identification.md) | the identification task and its report |
| [Masking](toolkit/masking.md) | the masking task, its providers, and the predefined relationships |
| [Vulnerability assessment](toolkit/vulnerability.md) | the vulnerability assessment task |
| [Anonymization](toolkit/anonymization.md) | the anonymization task, its constraints, and the information loss metrics |
| [Transaction uniqueness](toolkit/transaction_uniqueness.md) | the transaction uniqueness task |

### Spark wrappers

| Page | What it covers |
|---|---|
| [Overview](spark/README.md) | building the wrappers and running a task on a cluster |
| [Identification](spark/identification.md) | the identification executor and its configuration |
| [Masking](spark/masking.md) | the masking executor, the supported formats, and its configuration |
| [Vulnerability detection](spark/vulnerability.md) | the vulnerability detection executor |
| [Risk estimation](spark/risk-estimation.md) | the risk estimation executor |
| [Anonymization](spark/anonymization.md) | the anonymization executor and its configuration |
| [Transaction uniqueness](spark/transaction-uniqueness.md) | the transaction uniqueness executor |

### REST service and web UI

| Page | What it covers |
|---|---|
| [Overview](rest/README.md) | running the demo and a walkthrough of the web UI |
| [Endpoint reference](rest/endpoints.md) | every endpoint, its parameters, and its answers |
