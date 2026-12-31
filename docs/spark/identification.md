[Documentation](../README.md) › [Spark wrappers](README.md) › Identification

# Identification — Spark

## Invoking the type identification

The identification task runs through the generic driver, with a task configuration whose `task` is `Identification`:

```
spark-submit \
	--class com.ibm.research.drl.dpt.spark.DPTSparkDriver \
	data-privacy-toolkit-spark-$VERSION-all.jar \
	-i test.csv \
	-c identification_conf.json \
	-o report.json
```

where `identification_conf.json` is the configuration file, `test.csv` is the input and `report.csv` the output report. The driver takes `-i` (input path), `-o` (output path) and `-c` (path to the configuration file, in JSON or YAML); `-n` gives the Spark application a name and `-a` passes additional task arguments.

## Writing the configuration file
The identification action requires a configuration file in order to understand the input format and to control the identification behavior.

This is a sample template for the identification configuration:

```json
{
  "task": "Identification",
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
    "datasourceURL": "report.csv",
    "format": "CSV",
    "options": {
      "hasHeader": true,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "taskOptions": {
    "localization": null,
    "identifiers": null,
    "firstN": 0,
    "sampleSize": 0.0,
    "configuration": {
      "identificationStrategy": "FREQUENCY_BASED",
      "defaultPriority": 50,
      "defaultFrequencyThreshold": 20,
      "considerEmptyForFrequency": false,
      "priorities": {
        "EMAIL": 90
      },
      "frequencyThresholds": {}
    }
  }
}
```

**Explanation**

* *inputOptions* and *outputOptions* say where the data comes from and where the report goes: a `referenceType` of `File` with its `datasourceURL`, the `format` and the format-specific `options` (for CSV: `hasHeader`, `fieldDelimiter`, `quoteChar` and `trimFields`). The `format` supports the same values as everywhere else:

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

* *taskOptions* controls the identification itself:
  * `identifiers` selects which identifiers to load: `null` loads the system default list, and the [section below](#customizing-the-list-of-identifiers) describes custom lists.
  * `firstN` inspects only the first N records of the input; `sampleSize`, a value between 0 and 1, inspects a sample of the data instead. Set at most one of the two.
  * `localization` selects the language of the localized identifiers, when [localization](../api/localization.md) is in use.
  * `configuration` holds the identification strategy: `identificationStrategy` (`FREQUENCY_BASED` or `PRIORITY_BASED`), the `defaultPriority` with per-type `priorities`, the `defaultFrequencyThreshold` with per-type `frequencyThresholds`, and `considerEmptyForFrequency`, which says if empty values count towards the frequency calculation.

**Example for CSV files**

In this example, we inspect a CSV file and only consider a sample of it, with the priority-based strategy:

```json
{
  "task": "Identification",
  "inputOptions": {
    "referenceType": "File",
    "datasourceURL": "test.csv",
    "format": "CSV",
    "options": {
      "hasHeader": false,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "outputOptions": {
    "referenceType": "File",
    "datasourceURL": "report.csv",
    "format": "CSV",
    "options": {
      "hasHeader": true,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "taskOptions": {
    "sampleSize": 0.01,
    "configuration": {
      "identificationStrategy": "PRIORITY_BASED",
      "defaultPriority": 50,
      "defaultFrequencyThreshold": 20,
      "considerEmptyForFrequency": false,
      "priorities": {
        "EMAIL": 90
      },
      "frequencyThresholds": {}
    }
  }
}
```

## Identification strategies

The identification component includes two strategies for inferring the best type: frequency based and priority based.

For each type detected, the engine checks the frequency threshold (as defined in `defaultFrequencyThreshold` or the `frequencyThresholds`). If the threshold is not exceeded, the type is ignored.

Once the frequency threshold is exceeded, the priority mechanism is invoked to infer tge best type. Frequency-based strategy selects the type with the highest frequency.  If two types have the same frequency, the one with the highest priority wins. Priority-based strategy selects the type with the highest priority. If two types have the same priority, the one with the highest frequency wins.


## Output structure

The output is a data set with one row per field of the input:

* *Field Name* is the field, in the [path notation](#path-notation) of the input format
* *Best Type* is the type inferred for it, with the strategy configured in `taskOptions`
* *Proof* maps every type detected for the field to the number of values that matched it

For example:

```csv
Field Name,Best Type,Proof
id,NUMERIC,"{""NUMERIC"":66}"
email,EMAIL,"{""EMAIL"":60,""EMPTY"":6}"
```

## Path notation

### CSV 

Fields are named after the column names as specified in the CSV header. If the header is missing the fields will be named `Column 0`, `Column 1`, etc.

### PARQUET

The field name as specified in the Parquet headers

### JSON 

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

### XML 

The path notation follows the XPath standards.

### DICOM 

The path notation is `(group number, element number)` where the group and element numbers are represented by their hex values. The full list of tags can be viewed
here [DICOM tags](https://www.dicomlibrary.com/dicom/dicom-tags/)

### HL7

The notation of the element paths is based on the xref path defined here: [Terser documentation](https://hapifhir.github.io/hapi-hl7v2/base/apidocs/ca/uhn/hl7v2/util/Terser.html)

### XLS/XLSX

The path notation is the following: `/workbook_name/cell_reference`. The `workbook_name` is the workbook name. The `cell_reference` can either refer to :

* a single cell. In that case the notation is `$column$row`, for example `$A$2`.
* a range of cells. In that case the notation is `$column1$row1:$column2$row2`, for example `$A$2:$D$4`. The first cell reference defines the upper left cell of the region and the second one the bottom right cell.


## Customizing the list of identifiers


If the `identifiers` option is set to null, then the system defaults will be loaded.
However, the user might want to customize the list of identifiers to run. In that case,
the `identifiers` option can be an array that contains either the FQCN of the identifiers to load or the specifications of a pluggable identifier.
For example, if we want to load only the email identifier, the configuration must look like the following:

```json
{
  "task": "Identification",
  "inputOptions": {
    "referenceType": "File",
    "datasourceURL": "test.csv",
    "format": "CSV",
    "options": {
      "hasHeader": false,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "outputOptions": {
    "referenceType": "File",
    "datasourceURL": "report.csv",
    "format": "CSV",
    "options": {
      "hasHeader": true,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "taskOptions": {
    "identifiers": [
  	"com.ibm.research.drl.dpt.providers.identifiers.EmailIdentifier"
  ],
    "configuration": {
      "identificationStrategy": "PRIORITY_BASED",
      "defaultPriority": 50,
      "defaultFrequencyThreshold": 20,
      "considerEmptyForFrequency": false,
      "priorities": {},
      "frequencyThresholds": {}
    }
  }
}
```

The FQCN can be retrieved from the table of the following section.

If we want to load a pluggable identifier, then in the `identifiers` list we need to specify an object. There are two types of pluggable identifiers: regex-based and dictionary-based. 

Pluggable regex identifiers expect a list of regular expressions in their configuration. The regex engine will look for matches of these patterns on the entire input and not a part of it. If a match is found the identifier will return true. If the matching regex contains groups, then the identifier will return the offset and depth of the first group only. For example, if the regex is `foo(.*)` and the input is `foobar`, the pluggable identifier will return that the match started at offset 3 with depth 3 (the `bar` part)

If we want to load a regex-based identifier, then the object should look like this:

```json
{
	"type": "REGEX",
	"providerType": "MY_TYPE",
	"regex": [
		".*foo.*"
	],
	"isPOSIndependent": true
}
```

* `type` should be `REGEX`
* `providerType` is the name of the detected type we want to report. It can be any of the existing types or an entirely new one
* `regex` is a list of regular expressions. See [https://docs.oracle.com/javase/8/docs/api/java/util/regex/Pattern.html](https://docs.oracle.com/javase/8/docs/api/java/util/regex/Pattern.html) for specifications.
* the `isPOSIndependent` flag is optional. It control if we want this identifier to be independent of part-of-speech type when using it within natural language text identification. The default value is true.

If we want to load a dictionary-based identifier, then the object should look like this:

```json
{
	"type": "DICTIONARY",
	"providerType": "MY_TYPE",
	"terms": [
		"foo"
	],
	"ignoreCase": false,
	"isPOSIndependent": true
}
```

* `type` should be `DICTIONARY`
* `providerType` is the name of the detected type we want to report. It can be any of the existing types or an entirely new one
* `terms` is a list of the dictionary terms
* `ignoreCase` is a boolean flag that denotes if we want to ignore case when we are looking the dictionary terms in the data
* the `isPOSIndependent` flag is optional. It controls if we want this identifier to be independent of part-of-speech type when using it within natural language text identification. The default value is true.

In the example below, we load the email identifier, the URL identifier and a pluggable regex-based identifier together:

```json
{
  "task": "Identification",
  "inputOptions": {
    "referenceType": "File",
    "datasourceURL": "test.csv",
    "format": "CSV",
    "options": {
      "hasHeader": false,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "outputOptions": {
    "referenceType": "File",
    "datasourceURL": "report.csv",
    "format": "CSV",
    "options": {
      "hasHeader": true,
      "fieldDelimiter": ",",
      "quoteChar": "\"",
      "trimFields": false
    }
  },
  "taskOptions": {
    "identifiers": [
  	"com.ibm.research.drl.dpt.providers.identifiers.EmailIdentifier",
  	{
		"type": "REGEX",
		"providerType": "MY_TYPE",
		"regex": [
			".*foo.*"
		]
	},
	"com.ibm.research.drl.dpt.providers.identifiers.URLIdentifier"
  ],
    "configuration": {
      "identificationStrategy": "PRIORITY_BASED",
      "defaultPriority": 50,
      "defaultFrequencyThreshold": 20,
      "considerEmptyForFrequency": false,
      "priorities": {},
      "frequencyThresholds": {}
    }
  }
}
```

## List of entities recognized

What follows is the list of identifiers available with the command line version of DPT. The list can be extended with any class implementing the `com.ibm.research.drl.dpt.providers.identifiers.Identifier` interface that is available in the class path of the executing JVM.

| Full Name                                                                             | Short Name          |
|----------------------------------------------------------------------------------------|---------------------|
| com.ibm.research.drl.dpt.providers.identifiers.AddressForFreeTextIdentifier            | ADDRESS             |
| com.ibm.research.drl.dpt.providers.identifiers.AddressIdentifier                       | ADDRESS             |
| com.ibm.research.drl.dpt.providers.identifiers.AgeIdentifier                           | AGE                 |
| com.ibm.research.drl.dpt.providers.identifiers.AnimalSpeciesIdentifier                 | ANIMAL              |
| com.ibm.research.drl.dpt.providers.identifiers.ATCIdentifier                           | ATC                 |
| com.ibm.research.drl.dpt.providers.identifiers.CaseInsensitiveNameIdentifier           | NAME                |
| com.ibm.research.drl.dpt.providers.identifiers.CityIdentifier                          | CITY                |
| com.ibm.research.drl.dpt.providers.identifiers.ContinentIdentifier                     | CONTINENT           |
| com.ibm.research.drl.dpt.providers.identifiers.CountryIdentifier                       | COUNTRY             |
| com.ibm.research.drl.dpt.providers.identifiers.CountyIdentifier                        | COUNTY              |
| com.ibm.research.drl.dpt.providers.identifiers.CreditCardIdentifier                    | CREDIT_CARD         |
| com.ibm.research.drl.dpt.providers.identifiers.CreditCardTypeIdentifier                | CREDIT_CARD_TYPE    |
| com.ibm.research.drl.dpt.providers.identifiers.DateTimeIdentifier                      | DATETIME            |
| com.ibm.research.drl.dpt.providers.identifiers.DayIdentifier                           | DAY                 |
| com.ibm.research.drl.dpt.providers.identifiers.DependentIdentifier                     | DEPENDENT           |
| com.ibm.research.drl.dpt.providers.identifiers.EmailIdentifier                         | EMAIL               |
| com.ibm.research.drl.dpt.providers.identifiers.FreeTextNamesIdentifier                 | NAME                |
| com.ibm.research.drl.dpt.providers.identifiers.FrenchNationalIDIdentifier              | FRANCE_INSEE        |
| com.ibm.research.drl.dpt.providers.identifiers.GenderIdentifier                        | GENDER              |
| com.ibm.research.drl.dpt.providers.identifiers.GermanTaxIdentificationNumberIdentifier | GERMAN_TIN          |
| com.ibm.research.drl.dpt.providers.identifiers.HolidayIdentifier                       | HOLIDAY             |
| com.ibm.research.drl.dpt.providers.identifiers.HospitalIdentifier                      | HOSPITAL            |
| com.ibm.research.drl.dpt.providers.identifiers.IBANIdentifier                          | IBAN                |
| com.ibm.research.drl.dpt.providers.identifiers.ICDv9Identifier                         | ICDv9               |
| com.ibm.research.drl.dpt.providers.identifiers.IMEIIdentifier                          | IMEI                |
| com.ibm.research.drl.dpt.providers.identifiers.IMSIIdentifier                          | IMSI                |
| com.ibm.research.drl.dpt.providers.identifiers.InternationalPhoneIdentifier            | PHONE               |
| com.ibm.research.drl.dpt.providers.identifiers.IPAddressIdentifier                     | IP_ADDRESS          |
| com.ibm.research.drl.dpt.providers.identifiers.ItalianFiscalCodeIdentifier             | ITALIAN_FISCAL_CODE |
| com.ibm.research.drl.dpt.providers.identifiers.ItalianStopWordsIdentifier              | STOP_WORDS          |
| com.ibm.research.drl.dpt.providers.identifiers.ItalianVATCodeIdentifier                | ITALIAN_VAT         |
| com.ibm.research.drl.dpt.providers.identifiers.LatitudeLongitudeIdentifier             | LATITUDE_LONGITUDE  |
| com.ibm.research.drl.dpt.providers.identifiers.LiteralDateIdentifier                   | DATETIME            |
| com.ibm.research.drl.dpt.providers.identifiers.LocaleDateIdentifier                    | DATETIME            |
| com.ibm.research.drl.dpt.providers.identifiers.LotusNotesIdentifier                    | PERSON              |
| com.ibm.research.drl.dpt.providers.identifiers.MACAddressIdentifier                    | MAC_ADDRESS         |
| com.ibm.research.drl.dpt.providers.identifiers.MaritalStatusIdentifier                 | MARITAL_STATUS      |
| com.ibm.research.drl.dpt.providers.identifiers.MedicalAbbreviationIdentifier           | MEDICAL_ABBREVIATION|
| com.ibm.research.drl.dpt.providers.identifiers.MedicalPatternIdentifier                | MRN                 |
| com.ibm.research.drl.dpt.providers.identifiers.MedicineIdentifier                      | MEDICINE            |
| com.ibm.research.drl.dpt.providers.identifiers.MonthIdentifier                         | MONTH               |
| com.ibm.research.drl.dpt.providers.identifiers.NameIdentifier                          | NAME                |
| com.ibm.research.drl.dpt.providers.identifiers.NumericIdentifier                       | NUMERIC             |
| com.ibm.research.drl.dpt.providers.identifiers.OccupationIdentifier                    | OCCUPATION          |
| com.ibm.research.drl.dpt.providers.identifiers.OSIdentifier                            | OS-NAMES            |
| com.ibm.research.drl.dpt.providers.identifiers.PatientIDIdentifier                     | EMAIL               |
| com.ibm.research.drl.dpt.providers.identifiers.PhoneIdentifier                         | PHONE               |
| com.ibm.research.drl.dpt.providers.identifiers.POBOXIdentifier                         | ADDRESS             |
| com.ibm.research.drl.dpt.providers.identifiers.RaceEthnicityIdentifier                 | RACE                |
| com.ibm.research.drl.dpt.providers.identifiers.ReligionIdentifier                      | RELIGION            |
| com.ibm.research.drl.dpt.providers.identifiers.SortCodeIdentifier                      | SORT_CODE           |
| com.ibm.research.drl.dpt.providers.identifiers.SSNUKIdentifier                         | SSN_UK              |
| com.ibm.research.drl.dpt.providers.identifiers.SSNUSIdentifier                         | SSN_US              |
| com.ibm.research.drl.dpt.providers.identifiers.StatesUSIdentifier                      | STATES_US           |
| com.ibm.research.drl.dpt.providers.identifiers.SWIFTCodeIdentifier                     | SWIFT               |
| com.ibm.research.drl.dpt.providers.identifiers.UKPostCodeIdentifier                    | POSTCODE            |
| com.ibm.research.drl.dpt.providers.identifiers.URLIdentifier                           | URL                 |
| com.ibm.research.drl.dpt.providers.identifiers.USPhoneIdentifier                       | PHONE               |
| com.ibm.research.drl.dpt.providers.identifiers.VINIdentifier                           | VIN                 |
| com.ibm.research.drl.dpt.providers.identifiers.YOBIdentifier                           | YOB                 |
| com.ibm.research.drl.dpt.providers.identifiers.ZIPCodeIdentifier                       | ZIPCODE             |

## Errors

A runtime exception will be thrown at the following cases:

* misconfiguration in the configuration file (wrong types or values)
* the input file cannot be found
* the user has no permission to read the input file or write to the output directory



