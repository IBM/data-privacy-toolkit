[Documentation](../README.md) › [REST service and web UI](README.md) › Endpoint reference

# REST API reference

The endpoints of the example REST service. It listens on `127.0.0.1:8080` by
default (`SERVER_ADDRESS`, `SERVER_PORT`); see the
[landing page](README.md) for how to run it, and for the warning about what
this service is — and is not.

Rejections answer `400` with a JSON body `{"error": "..."}` naming the
problem. The data set travels in the request, and the protected data comes
back in the response: nothing is stored server-side.

## Information

Read-only endpoints, used by the web UI to build its forms. All return JSON.

| Endpoint | Returns |
|---|---|
| `GET /api/information/identifiers` | the types the identification can detect |
| `GET /api/information/maskingProviders` | the masking providers, with their options |
| `GET /api/information/configuration` | the default masking configuration, option by option |
| `GET /api/information/informationLoss` | the information loss metrics |
| `GET /api/information/riskIdentification` | the risk metrics |
| `GET /api/information/anonymizationProviders` | the anonymization algorithms |
| `GET /api/information/defaultConfiguration/{algorithm}` | the default constraints of an anonymization algorithm |
| `GET /api/information/hierarchy/{type}` | the generalization hierarchy of a type, when it has one |

## Identifying the types of the columns

```
POST /api/feature/identify/{hasHeader}
```

The body is the data set as CSV (`text/csv`); `hasHeader` says whether the
first row carries the column names. The optional query parameters are
`delimiter` (default `,`), `quoteChar` (default `"`) and `sampleSize` (how many
rows to look at; default all).

The answer is a JSON object mapping every column name to the type detected for
it; the `name` field of the value is the type name:

```json
{
  "Column 0": { "name": "NAME" },
  "Column 3": { "name": "EMAIL" },
  "Column 4": { "name": "PHONE" }
}
```

## Finding the privacy vulnerabilities

```
POST /api/feature/analyze/{algorithm}/{k}/{hasHeader}
```

The body is the data set as CSV. The algorithm is one of `brute` (the
default), `ducc`, `fpvi` or `mtra`; `k` is the minimum size an equivalence
class should have.

The answer is a JSON array with one entry per combination of columns that
appears in fewer than `k` records — every `items` list is a set of
quasi-identifiers that puts individuals at risk:

```json
[
  { "itemSet": { "items": [0] } },
  { "itemSet": { "items": [1, 4] } }
]
```

## Masking the direct identifiers

```
POST /api/feature/mask/{hasHeader}/{useCompound}
```

A multipart request with three fields: `dataset` (the CSV), `fields` (a JSON
object mapping column names to masking providers, e.g.
`{"Column 1": {"name": "REDACT"}}`; an empty name picks the default provider)
and `configuration` (a JSON object with the `options` to override). The answer
is the masked data set as CSV.

The configuration is validated before anything runs: options that reference
server-side resources (`persistence.*`, `dictionaryBased.mask.filename`,
`freetext.mask.*Filename`) cannot be changed by the caller, options must match
the type of the server default, and a masking provider that does not exist is
rejected instead of being silently replaced.

## Anonymizing the quasi-identifiers

```
POST /api/feature/anonymize/{algorithm}/{hasHeader}
```

A multipart request with: `dataset`, `lossMetric` (one of the values of
`GET /api/information/informationLoss`), `configuration` (the privacy
constraints, e.g. `{"k": 2, "suppressionRate": 10, "epsilon": 1.0}`), `kQuasi`
(the columns to generalize, e.g. `[4, 5, 6]`), `eQuasi` and `sensitive` (both
possibly empty arrays) and `fields` (the type of each column, as identified).
The algorithm is `OLA` or `Mondrian`.

The answer is a JSON object:

```json
{
  "dataset": "...the anonymized data set, as CSV...",
  "informationLossResult": { "result": 0.18, "lowerBound": 0.0, "upperBound": 1.0 },
  "columnInformation": [ ... ],
  "suppression": 1.5
}
```

## Exploring risk and utility

```
POST /api/feature/explore/{hasHeader}
```

Anonymizes the data set with OLA for every pair of `k` and maximum suppression
in the requested ranges, so the parameters can be chosen by looking at the
trade-off instead of guessing. The ranges are query parameters (`minK`,
`maxK`, `kInterval`, `minSuppression`, `maxSuppression`, `suppressionInterval`);
the data and the column choices are multipart fields (`data`, `fields`,
`vulnerabilities`, `sensitive`, `linkingAttributes`).

A request is limited to 100 pairs; larger requests are rejected. Pairs that no
generalization can satisfy — for instance a `k` larger than the data set — are
left out of the answer. The population used by the risk metrics is the optional
`population` query parameter, by default ten times the size of the data set.
For each pair, the answer reports the suppression actually needed, the
generalization levels chosen, the information loss under every metric that
applies, and the re-identification risk (`KRM`, `FKRM` and `BINOM`), which the
web UI plots.
