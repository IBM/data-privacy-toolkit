[Documentation](../README.md) › [Java API](README.md) › Localization

# Localization

## Loading localized resources programmatically

In our example, let's assume that we need to register a new localization for races/ethnicities. The dictionary content is located in file `/tmp/races_fantasy.csv` and contains two entries: `Goblin` and `Elf`. The new locale is called `fantasy`. It is very important that the registration process needs to be done BEFORE the instantiation of masking providers

```java
import com.ibm.research.drl.dpt.util.localization.LocalizationManager;
import com.ibm.research.drl.dpt.util.localization.Resource;
import com.ibm.research.drl.dpt.providers.masking.RaceEthnicityMaskingProvider;

 public void testNewExternalResources() throws Exception {
        //this is the file containing the dictionary content
        String filePath = "/identifier/races_fantasy.csv"; 
        
        //this is the locale code
        String newCountryCode = "fantasy";
        
        final LocalizationManager manager = LocalizationManager.getInstance();

		 //we first register the country code
        manager.registerCountryCode(newCountryCode);

        //each resource loaded is assigned to a country code and a Resource object. 
        //See the Section below for the list of resource names
        manager.registerResource(Resource.RACE_ETHNICITY, newCountryCode, filePath);
       
        //AFTER the resource is registered, we can start instantiating
        //identifiers and masking providers
        
        RaceEthnicityMaskingProvider maskingProvider = new RaceEthnicityMaskingProvider();
        //this will randomly print either Goblin or Elf
        System.out.println(maskingProvider.mask("Goblin"));
    }
```

### List of resources

The `Resource` enumeration lists the resources that can be localized. Each one
is registered for a locale with
`LocalizationManager.registerResource(Resource, locale, path)`, as in the
example above.

| Resource | Content |
|---|---|
| `PUBLIC_SUFFIX_LIST` | public suffixes, used by the e-mail and URL providers |
| `SWIFT` | SWIFT/BIC codes |
| `RELIGION` | religions |
| `MARITAL_STATUS` | marital statuses |
| `CREDIT_CARD_TYPE` | credit card vendors |
| `OCCUPATION` | occupations |
| `CITY` | city names |
| `CONTINENT` | continent names |
| `COUNTRY` | country names |
| `PHONE_CALLING_CODES` | international calling codes |
| `PHONE_AREA_CODES` | phone area codes |
| `POSTAL_CODES` | postal codes |
| `WMI` | world manufacturer identifiers, used by the VIN provider |
| `STREET_NAMES` | street names |
| `FIRST_NAME_FEMALE` | female first names |
| `FIRST_NAME_MALE` | male first names |
| `LAST_NAME` | last names |
| `ATC_CODES` | ATC medicine codes |
| `MEDICINES` | medicine names |
| `IMSI` | IMSI prefixes |
| `HOSPITAL_NAMES` | hospital names |
| `TACDB` | type allocation codes, used by the IMEI provider |
| `RACE_ETHNICITY` | races and ethnicities |
| `STATES_US` | US states |
| `GENDER` | genders |
| `COUNTY` | counties |
| `ZIPCODE` | ZIP codes |
| `STREET_TYPES` | street types |
| `DEPENDENT` | dependents |
| `MONTH` | month names |
| `DAY` | day names |
| `ANIMAL` | animal species |
| `SSNUK_PREFIXES` | UK social security number prefixes |

#### Notes

For proper output format, the JVM needs to be set up to use UTF-8

Two options:

a) use `-Dfile.encoding=UTF-8` option when invoking the toolkit

b) set the value of LC_ALL environmental variable in the shell where the toolkit will run: `export LC_ALL="en_US.UTF-8"`
