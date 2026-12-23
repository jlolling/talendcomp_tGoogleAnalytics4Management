# Talend User-Component tGoogleAnalytics4Management
This component is dedicated to work with the Google Analytics 4 (GA4) - successor of the former Google Analytics now called Universal Analytics.
The component has currently limited capabilities compared to the component tGoogleAnalyticsInput (dedicated to UA) because of the Beta-state of the Google API. 

The component provides the ability to fetch metadata like accounts, properties, dimensions and metrics in the same way as we know it from the tGoogleAnalyticsManagement. This helps to migrate smoothly from the now out-dated Google Universal Analytics (live ended at 2023-06-01) to the new Google Analytics 4 (which API is unfortunately still beta).

Differences to the former component (tGoogleAnalyticsInput):
* Use for authorization only the json key file. This allows only by changing this file to switch from personal accounts to service accounts without changing the component configuration
* We do not have the same function set as in the former component because Google has not fully developed the API for GA4 - it is still beta and by far not finished.

## Documentation

- [tGoogleAnalytics4Management](doc/tGoogleAnalytics4Management.md): output flows, settings, scenarios
- Related: [tGoogleAnalytics4Input](https://github.com/jlolling/talendcomp_tGoogleAnalytics4Input/blob/master/doc/tGoogleAnalytics4Input.md) reads the reports

## Compatibility
The component works with Talend Studio and with [Talaxie](https://talaxie.github.io/) ([talaxie.deilink.fr](https://talaxie.deilink.fr)), the open source alternative to Talend Studio.
Since version 1.5 the component is built for Java 17 and therefore needs a Studio and job runtime with Java 17 (Talend 8 or Talaxie).

## Running the tests
The JUnit test `TestGoogleAnalyticsManagement` runs real requests against the Google Analytics 4 API. It needs a Google service account (or user) JSON key file with read access to a GA4 property.

The settings are read from the file `ga4_input_test.properties` in your home directory. The tests of tGoogleAnalytics4Input and tGoogleAnalytics4Management share this file. This project only uses `credential.file`; the other keys can stay in the file.
If the file does not exist, the tests are skipped and the build still succeeds.

Example `~/ga4_input_test.properties` (a template is in `src/test/resources/ga4_input_test.properties.example`):

```properties
# required (used by both projects)
credential.file=/path/to/service-account.json

# used only by tGoogleAnalytics4Input
property.id=123456789
start.date=2026-01-01
end.date=2026-01-31
dimensions=country
metrics=my_value = activeUsers/2
dimension.filters=country!=United States
metric.filters=my_value>1
fetch.size=0
timeout.seconds=240
```

Run the tests:

```bash
mvn test                                                   # uses ~/ga4_input_test.properties
mvn test -Dga4.test.properties=/path/to/other.properties   # uses another file
mvn package -DskipTests                                    # build without calling the API
```

The test passes if at least one account, one property, one dimension and one metric are returned.
