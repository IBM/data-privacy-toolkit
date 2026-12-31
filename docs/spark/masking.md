[Documentation](../README.md) › [Spark wrappers](README.md) › Masking

# Masking — Spark

## Invoking the masking

The masking task runs through the generic driver, with a task configuration whose `task` is `Masking`:

```
spark-submit \
	--class com.ibm.research.drl.dpt.spark.DPTSparkDriver \
	data-privacy-toolkit-spark-$VERSION-all.jar \
	-i test.csv \
	-c masking_conf.json \
	-o masked_output
```

where `masking_conf.json` is the masking configuration file, `test.csv` is the input and `masked_output` the output. The driver takes `-i` (input path), `-o` (output path) and `-c` (path to the configuration file, in JSON or YAML); `-n` gives the Spark application a name and `-a` passes additional task arguments.

## Invoking the Spark API

The masking can also be embedded in a Spark application, without going through the driver:

```java
import com.ibm.research.drl.dpt.configuration.ConfigurationManager;
import com.ibm.research.drl.dpt.configuration.DataMaskingOptions;
import com.ibm.research.drl.dpt.spark.masking.DataMasking;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;

public Dataset<Row> maskDataset(Dataset<Row> input, DataMaskingOptions maskingOptions) {
	ConfigurationManager configurationManager = new ConfigurationManager();
	return DataMasking.run(configurationManager, maskingOptions, input);
}
```

where `maskingOptions` carries the `toBeMasked` map and the input and output formats described by the `taskOptions` of the configuration file below.

## Writing the masking configuration file

The masking action requires a configuration file in order to understand the input formats, the fields in the file and the masking configuration for each field.

This is a sample template for the masking configuration:

```json
{
  "task": "Masking",
  "inputOptions": {
    "referenceType": "File",
    "datasourceURL": "test.csv",
    "format": "CSV",
    "options": {
      "hasHeader": false,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": true
    }
  },
  "outputOptions": {
    "referenceType": "File",
    "datasourceURL": "masked_output",
    "format": "CSV",
    "options": {
      "hasHeader": false,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": true
    }
  },
  "taskOptions": {
    "toBeMasked": {
      "email": { "providerType": "EMAIL", "targetPath": "email" }
    },
    "predefinedRelationships": {},
    "maskingProviders": "",
    "maskingProvidersConfig": {
      "_fields": {},
      "_defaults": {}
    }
  }
}
```

**Explanation**

* *inputFormat*: defines the input format for the export.

The following data input formats are supported:

| Data input format type enumeration |
|------------------------------------|
| CSV                                |
| JSON                               |
| DICOM                              |
| XLS                                |
| XLSX                               |
| XML                                |
| HL7                                |
| FHIR_JSON                          |
| PARQUET                            |
| VCF                                |

* *toBeMasked* is a dictionary that maps the field names with their masking provider. The keys of the dictionary are the field names. The value for each is an object with the `providerType` — the name of the masking provider, see below section "Masking configuration options" for the full list of those available — and the `targetPath`, the field of the output the masked value lands in, which is usually the same name. The number of the keys does not necessarily need to be equal to the number of fields in the file: only the fields present in the *toBeMasked* dictionary will be masked. For example, if we have three fields f1, f2 and f3 and we want to mask f2 using the `SHIFT` masking provider and f3 using the `BINNING` masking provider, then *toBeMasked* should look like this:

```json
	"toBeMasked" : {
		"f2": { "providerType": "SHIFT", "targetPath": "f2" },
		"f3": { "providerType": "BINNING", "targetPath": "f3" }
	}
```

In the example above, the masked result of `f2` column will be saved to the same column. In case the user does not want inline replacement, then they can specify the target path to save the masking result in the following way:

```json
	"toBeMasked" : {
		"f2": { "providerType": "SHIFT", "targetPath": "f4" },
		"f3": { "providerType": "BINNING", "targetPath": "f3" }
	}
```

This way, the masked values of `f2` will be saved to column `f4`.

* `predefinedRelationships` include the relationships between fields. See section below for more details. If there are no relationships, the field can be omitted or set to `null` or be an empty array.
* `maskingProvidersConfig` holds the masking configuration itself: the per-field overrides in its *_fields* dictionary, keyed by the field names of the data, and the global overrides in its *_defaults* dictionary (see below section "Masking configuration options" for more details).
* *inputOptions* and *outputOptions* say where the data comes from and where it goes: the `format` and its `options` (`hasHeader`, `fieldDelimiter`, `quoteChar` and `trimFields` for CSV).

**Example for CSV files**

The following examples assumes two columns in the CSV dataset: f0 and f1. We set that f0 will be masked using the `SHIFT` masking provider.

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,

  "toBeMasked" : {
  	"Column 0": { "providerType": "SHIFT", "targetPath": "Column 0" },
	},

  "inputFormat": "CSV",
  "outputFormat": "CSV",

  "_fields" : {
  },
  "_defaults": {
  }
}
```


## Masking configuration options

The masking providers are configured through the `_defaults` and `_fields`
sections of the configuration file. The
[masking configuration reference](../api/masking.md#maskconf) explains how the
two sections combine, and [consistent masking](../api/masking.md#persistent)
how to keep the same output for the same input across runs.

## Predefined relationships

The `predefinedRelationships` list includes a list of relationships between fields.
Each relationship is an object. An example relationship is shown below:

```json
"predefinedRelationships" : [
    {
      "fieldName": "date",
      "relationshipType": "KEY",
      "valueClass": "DATE",
      "operands": [
        {
          "name": "id",
          "type": "NUMERIC"
        }
      ]
    }
  ],
```

Each relationship needs to define the following keys:

* `fieldName` which is the name of the field for which the relationship is about
* `valueClass` , this can be `TEXT`, `DATE`
* a list of operands defined by the `operands` array. Each operand is an object with two keys: `name` which is the field name of the operand and `type` which is the semantic type of the operand (unused for now)
* `relationshipType` which defines the relationship type between `fieldName` and its operands. Relationship types can be `EQUAL`, `LESS`, `GREATER`, `KEY` and `LINKED`.

The following compound relationships are supported:

| Masking provider | Relationship types             | Description                                                                                                                                                                                                                                                                |
|------------------|--------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| DATETIME         | LESS, GREATER, EQUAL, DISTANCE | The masked result will respect the date difference between the fields and its operands. LESS means we know that the date is before the operand, GREATER means it is after. The DISTANCE type identifies the distance on a value basis and respects it in the masked result |
| DATETIME         | KEY                            | The date will be masked using the operand as the key                                                                                                                                                                                                                       |
| REPLACE          | KEY                            | Check if we want to replace a value based on operand value                                                                                                                                                                                                                 |
| RATIO_BASED      | KEY                            | Use the operand as the ratio value to mask                                                                                                                                                                                                                                 |
| RATIO_BASED      | LINKED                         | Respect the ratio between the value to mask and the operand value                                                                                                                                                                                                          |
| COUNTRY          | LINKED                         | Mask the country value with the country where the operand value belongs (e.g. city)                                                                                                                                                                                        |
| CONTINENT        | LINKED                         | Mask the continent value with the continent where the operand value belongs (e.g. city or country)                                                                                                                                                                         |
| DUMMY            | EQUALS                         | Copies the value from the operand                                                                                                                                                                                                                                          |
| FREE_TEXT        | GREP\_AND\_MASK                | Gets the tokens from the operands and looks them up on the operator. Located tokens will be masked according to the configuration                                                                                                                                          |

## CSV masking

The following examples assumes two columns in the CSV dataset: f0 and f1. We set that f0 will be masked using the `SHIFT` masking provider.

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,
	
  "toBeMasked" : {
  	"Column 0": { "providerType": "SHIFT", "targetPath": "Column 0" },
	},

  "inputFormat": "CSV",
  "outputFormat": "CSV"
}
```

* The `delimiter` and `quoteChar` values are used to determine the delimiter and quote char being used for the CSV format and the *hasHeader* value is used to determine if the first row of the file should be treated as a header.
* `trimFields` specifies if we want to trim the trailing spaces of CSV fields

Fields are named after the column names as specified in the CSV header. If the header is missing the fields will be named `Column 0`, `Column 1`, etc.

## JSON masking

Let's assume that our input is the following input record:

```json
{
	"name" : "John",
	"surname" : "Smith"
}
```
and we want to use the name masking provider on the `name` field and the hashing masking provider on the `surname` field.


For JSON, we need to pass the following data masking options:

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,
  
  "toBeMasked" : {
  	"/name": { "providerType": "NAME", "targetPath": "/name" },
	"/surname": { "providerType": "HASH", "targetPath": "/surname" },
	},

  "inputFormat": "JSON",
  "outputFormat": "JSON"
}
```
The path notation follows the XPath standards. If an element is an array then the user has the option to specify either a specific index or  use `*` for the entire array. Assume the following JSON object

```json
{
   "a": {
       "b" : {
           "c" : [
              "value1",
              "value2",
              "value3"
           ]
       },
       "d": "foo@foo.com"
   }
}
```

If we want to specify the path for element `d` then we would write `a/b/d`.
If we want to get/process the second value of element `c` then we would write `/a/b/c/1` (the indexing is zero-based). If we want to process all elements of `c` then the path would be `/a/b/c/*`.

## XML masking

Let's assume that the input record is the following XML:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<note>
  <to>Tove</to>
  <from>Jani</from>
  <email>lala@gmail.com</email>
  <heading>Reminder</heading>
  <body>Don't forget me this weekend!</body>
</note>
```

and we want to hash the `email` record.

For XML, we need to pass the following data masking options:

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,

  "toBeMasked" : {
  	"/note/email": { "providerType": "HASH", "targetPath": "/note/email" },
	},

  "inputFormat": "XML",
  "outputFormat": "XML"
}
```

The path notation is the following: `/workbook_name/cell_reference`. The `workbook_name` is the workbook name. The `cell_reference` can either refer to :

* a single cell. In that case the notation is `$column$row`, for example `$A$2`.
* a range of cells. In that case the notation is `$column1$row1:$column2$row2`, for example `$A$2:$D$4`. The first cell reference defines the upper left cell of the region and the second one the bottom right cell.


## XLS/XLSX masking

The library supports masking of individual cells in XLS/XLSX spreadsheets.

Let us assume that our input spreadsheet has two workbooks, `notes` and `notes2`.
In the `notes` workbook we want to hash the contents of the cell A2 and in the
`notes2` workbook we want to hash the contents of the cell B2.

For spreadsheets, we need to pass the following data masking options:

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,
  
  "toBeMasked" : {
  	"/notes/$A$2": { "providerType": "HASH", "targetPath": "/notes/$A$2" },
	"/notes2/$B$2": { "providerType": "HASH", "targetPath": "/notes2/$B$2" },
	},

  "inputFormat": "XLS",
  "outputFormat": "XLS"
}
```

If the input format is XLSX, then we need to change the values of `inputFormat` and `outputFormat` to `XLSX`.

The path notation is the following: `/workbook_name/cell_reference`. The `workbook_name` is the workbook name. The `cell_reference` can either refer to :

* a single cell. In that case the notation is `$column$row`, for example `$A$2`.
* a range of cells. In that case the notation is `$column1$row1:$column2$row2`, for example `$A$2:$D$4`. The first cell reference defines the upper left cell of the region and the second one the bottom right cell.

By default, if a cell cannot be found, it will be ignored. For example, if `notes2` is not an existing workbook, the toolkit will silently ignore the masking rule. This behavior can change by setting the `excel.mask.ignoreNonExistent` configuration option to `false` in the `_defaults` or `_fields` section of the configuration.


## DICOM masking


The library supports the de-identification of DICOM attributes.

Let's assume we want to hash the patient tag (tag value is `(00010,00010)`) of a DICOM file. We need to pass the following masking options:

```json
{
  "delimiter": ",",
  "quoteChar": "\"",
  "hasHeader": false,
  "trimFields": false,

  "toBeMasked" : {
  	"(00010,00010)": { "providerType": "HASH", "targetPath": "(00010,00010)" },
	},

  "inputFormat": "DICOM",
  "outputFormat": "DICOM"
}
```

The path notation is `(group number, element number)` where the group and element numbers are represented by their hex values. 
The full list of tags can be viewed
here [DICOM tags](https://www.dicomlibrary.com/dicom/dicom-tags/)

## FHIR masking

The library supports the de-identification of JSON-based FHIR DSTUv2. Since the input format is JSON, the same principles apply from the JSON masking section. However, FHIR can contain complex objects, for example an Address object that needs to be masked on its entirety.

Let's assume we have a Patient resource and we want to hash the code found in path `/identifier/type/coding/code`, delete the field in `/identifier/type/coding/id` and use the FHIR Address masking provider for the `/address` field.

If we want to mask the example FHIR above, then we need to pass the following masking options:

```json
{
  "toBeMasked" : {
  		"Patient.code_hashing": { "providerType": "/identifier/type/coding/code:HASH", "targetPath": "Patient.code_hashing" },
	"Patient.id_delete": { "providerType": "/identifier/type/coding/id:Delete", "targetPath": "Patient.id_delete" },
	"Patient.address_mask": { "providerType": "/address:FHIR_Address", "targetPath": "Patient.address_mask" },
	},

  "inputFormat": "FHIR_JSON",
  "outputFormat": "FHIR_JSON"
}
```

We need to specify `FHIR` in the `jsonObjectType` so the library knows to treat it as a FHIR object.

The rules in `toBeMasked` follow the rules below:

1. The key of the rule needs to start with the resource name
2. The value of the rule consists of two parts, separated by semicolon. The first part is the JSON path of the field. The second one is the action to take. If the action is `Delete`, then the field will be deleted else the appropriate masking provider will be used.

## HL7 masking


This example shows how to mask a value in the HL7 object model.
Let's assume that the de-identification rule says that we need to hash the
`/.MSH-3-1` element of a v2.3 HL7 object.

We need to pass the following masking options:

```json
{
  "toBeMasked" : {
  	"/.MSH-3-1": { "providerType": "HASH", "targetPath": "/.MSH-3-1" },
	},

  "inputFormat": "HL7",
  "outputFormat": "HL7"
}
```
The notation of the element paths is based on the xref path defined here: [Terser documentation](https://hapifhir.github.io/hapi-hl7v2/base/apidocs/ca/uhn/hl7v2/util/Terser.html)

## VCF masking

VCF is very similar to CSV, but it lacks control of delimiters and quote characters. Headers are mandatory.

```json
{	
  "toBeMasked" : {
  	"INFO": { "providerType": "SHIFT", "targetPath": "INFO" },
	},

  "inputFormat": "VCF",
  "outputFormat": "VCF"
}
```

## Masking providers

The Spark wrappers use the masking providers of the library. The
[masking provider reference](../api/masking.md#masklist) lists every provider
with its options and system defaults, and the
[masking configuration](../api/masking.md#maskconf) explains how the
`_defaults` and `_fields` sections combine.

## Errors

A runtime exception will be thrown at the following cases:

* misconfiguration in the masking configuration file (wrong types or values)
* the input file cannot be found
* the user has no permission to read the input file or write to the output directory
