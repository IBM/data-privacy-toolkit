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
