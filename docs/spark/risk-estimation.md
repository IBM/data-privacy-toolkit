[Documentation](../README.md) › [Spark wrappers](README.md) › Risk estimation

# Risk estimation — Spark

## Invoking the dataset linking risk estimator

The estimator measures how easily records of an input data set can be linked to a knowledge base: for every generalization level of the anonymized columns, it joins the equivalence classes of the input with the (similarly generalized) classes of the knowledge base, and reports the linking risk of each class.

It can be invoked as:

```
spark-submit \
	--class com.ibm.research.drl.dpt.spark.risk.DatasetLinkingRiskEstimator \
	data-privacy-toolkit-spark-$VERSION-all.jar \
	-i input_path \
	-c linking_configuration.json \
	-o report
```

where `linking_configuration.json` is the configuration file, `input_path` is the input data set and `report` is the output directory.

The full list of parameters to the executor is:

| Parameter           | Description                                                               |
|---------------------|---------------------------------------------------------------------------|
| -i,--input \<arg\>  | Path to the file or directory to be processed (required)                  |
| -o,--output \<arg\> | Output directory (required)                                               |
| -c,--conf \<arg\>   | Path to the configuration file (required)                                 |
| -basePath \<arg\>   | Base path for reading partitioned data (optional)                         |

## Writing the configuration file

The configuration file has the following structure:

```json
{
  "target": "knowledge_base.csv",
  "targetFormat": "CSV",
  "targetAggregated": false,
  "targetCountColumn": "",
  "inputFormat": "CSV",
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,
  "columnInformation": [
    { "name": "ZIP", "target": "zip", "isAnonymised": false },
    { "name": "YOB", "target": "year_of_birth", "isAnonymised": true, "hierarchy": "YOB" }
  ]
}
```

where:

* `target`, `targetFormat` and `targetCountColumn` describe the knowledge base: where it is, in which format, and — when `targetAggregated` is `true` and the knowledge base comes pre-aggregated — which column carries the counts.
* `inputFormat`, `delimiter`, `quoteChar`, `hasHeader` and `trimFields` describe the input data set.
* `columnInformation` links the two: for every column of the input that takes part in the linking, `name` is the column in the input data set and `target` the matching column of the knowledge base. `isAnonymised` — required on every entry — marks the columns of the input that have been generalized, so that the knowledge base is generalized the same way before joining; the required `hierarchy` of an anonymized column is either the name of a well-known one (like `YOB` or `ZIPCODE`) or a materialized one, as a list of rows from the original value to the most general.

## Output structure

For every generalization level of the anonymized columns, the estimator writes to the output directory a CSV of `class size, risk` pairs, where the risk of a class is the reciprocal of the number of knowledge-base records that match it: a class that matches a single record has risk `1.0`.

## Errors

A runtime exception will be thrown in the following cases:

* misconfiguration in the configuration file (wrong types or values)
* the input file cannot be found
* the user has no permission to read the input file or write to the output directory
* no column information has been specified
