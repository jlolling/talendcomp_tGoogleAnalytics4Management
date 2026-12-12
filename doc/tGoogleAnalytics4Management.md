# tGoogleAnalytics4Management

Talend component to read the metadata of Google Analytics 4 (GA4): accounts, properties, and the dimensions and metrics (standard and custom) that can be used in reports.

> **Applies to:** component version 1.6 (`pom.xml`), code state December 2026.
> **Related component:** [tGoogleAnalytics4Input](https://github.com/jlolling/talendcomp_tGoogleAnalytics4Input/blob/master/doc/tGoogleAnalytics4Input.md) reads the reports. Installation, key file and access rights are the same for both components and are described there in more detail.

## Contents

1. [How it works](#how-it-works)
2. [Installation](#installation)
3. [Prerequisites](#prerequisites)
4. [Quick start](#quick-start)
5. [Basic settings](#basic-settings)
6. [Advanced settings](#advanced-settings)
7. [Output flows](#output-flows)
8. [Requests, retries and error handling](#requests-retries-and-error-handling)
9. [Return values](#return-values)
10. [Logging](#logging)
11. [Scenarios](#scenarios)
12. [Known limitations](#known-limitations)
13. [Troubleshooting](#troubleshooting)

## How it works

The component has four output flows: **Accounts**, **Properties**, **Dimensions** and **Metrics**. It reads only what the connected flows need, in this order:

1. **Accounts** (Admin API): always read, because the properties are listed per account.
2. **Properties** (Admin API): one request per account. Read if the flow *Properties*, *Dimensions* or *Metrics* is connected.
3. **Dimensions and metrics** (Data API, `getMetadata`): read if the flow *Dimensions* or *Metrics* is connected.
   - one request for the **standard** dimensions and metrics, which are the same for all properties. They are delivered with `PROPERTY_ID = 0`.
   - one request per property for its **custom** dimensions and metrics. Only the custom definitions are delivered, with the ID of the property.

All metadata is read first. Then the component delivers the flows in one loop: step *n* delivers the *n*-th account, the *n*-th property, the *n*-th dimension and the *n*-th metric. When a flow has no more records, it gets none in the remaining steps. Write each flow into its own target (table, `tHashOutput`); do not join them.

The component authenticates with a **JSON key file** only and creates a new client in every run.

## Installation

- Since version 1.5 the component is built for **Java 17**. It needs a Talend Studio and a job runtime with Java 17 (Talend 8 or [Talaxie](https://talaxie.github.io/)).
- Copy the folder `tGoogleAnalytics4Management` (from a release or from `target/components` after `mvn install`) into the user component folder of your Studio. How to set it up is described on the [help page for custom components](https://jan-lolling.de/).
- The component is in the palette under **Business/Google**. Its label in the palette is *Google Analytics 4 Metadata*.

## Prerequisites

1. In the Google Cloud project of the key file these APIs must be enabled:
   - **Google Analytics Admin API**: <https://console.cloud.google.com/apis/library/analyticsadmin.googleapis.com> (accounts and properties)
   - **Google Analytics Data API**: <https://console.cloud.google.com/apis/library/analyticsdata.googleapis.com> (dimensions and metrics)
2. A **JSON key file**, recommended of a service account. See [Prerequisites of tGoogleAnalytics4Input](https://github.com/jlolling/talendcomp_tGoogleAnalytics4Input/blob/master/doc/tGoogleAnalytics4Input.md#prerequisites).
3. The service account must have at least the role **Viewer** on the accounts or properties it shall see (Google Analytics *Admin > Account access management* or *Property access management*). The component delivers only what the service account can see.

## Quick start

1. Place a `tGoogleAnalytics4Management` in the job.
2. **Key File (\*.json):** path to the JSON key file.
3. Connect the flows you need (right click > *Row* > *accounts*, *properties*, *dimensions*, *metrics*) to `tLogRow` components and run the job.

![Demo job with all four flows](tGoogleAnalytics4Management_demo_job_design.png)

## Basic settings

The column *Input* names the kind of field:

| Input | Meaning |
|---|---|
| **Java code** (type) | Text field. The content is put into the generated job code as a Java expression of the given type: text in double quotes (`"country"`), numbers without. Context variables, `globalMap` values and method calls are possible (`context.my_value`). Optional fields can stay empty. |
| **Check box** | On or off. |
| **Schema** | Columns of an output flow. |

Check boxes and schemas are fixed when the job code is generated and cannot be set by a context variable. Some fields are only visible under the conditions given in their description.

| Setting (UI label) | Internal name | Input | Required | Default | Description |
|---|---|---|---|---|---|
| Key File (\*.json) | `JSON_KEY_FILE` | Java code (String, file path) | yes | – | Path to the JSON key file. The component fails at once if the file cannot be read. |
| Schema Accounts | `SCHEMA_ACCOUNTS` | Schema | | fixed | Read-only schema of the flow *Accounts*, see [Accounts](#accounts). |
| Schema Properties | `SCHEMA_PROPERTIES` | Schema | | fixed | Read-only schema of the flow *Properties*, see [Properties](#properties). |
| Schema Dimensions | `SCHEMA_DIMENSIONS` | Schema | | fixed | Read-only schema of the flow *Dimensions*, see [Dimensions](#dimensions). |
| Schema Metrics | `SCHEMA_METRICS` | Schema | | fixed | Read-only schema of the flow *Metrics*, see [Metrics](#metrics). |

The component has no *Die on Error* option: every error stops the job.

## Advanced settings

| Setting (UI label) | Internal name | Input | Default | Description |
|---|---|---|---|---|
| Wait time (ms) between requests | `WAIT_TIME_BETWEEN_REQUESTS` | Java code (number, used as long) | `800` | Pause after each step (accounts, properties, and each metadata request) to protect the API quota. Empty or `0` means 200 ms. |

## Output flows

### Accounts

Flow *Accounts* (connector `ACCOUNTS`), schema `SCHEMA_ACCOUNTS`.

| Column | Type | Description |
|---|---|---|
| `ACCOUNT_ID` | Long | Numeric account ID |
| `ACCOUNT_NAME` | String | Resource name, for example `accounts/123456` |
| `ACCOUNT_DISPLAY_NAME` | String | Name shown in Google Analytics |
| `ACCOUNT_CREATED` | Date | Creation time |
| `ACCOUNT_UPDATED` | Date | Time of the last change |
| `ACCOUNT_REGION_CODE` | String | Country of the business, for example `DE` |
| `ACCOUNT_IS_DELETED` | Boolean | Account is in the trash. Because the API does not list deleted accounts, this is always `false`. |

### Properties

Flow *Properties* (connector `PROPERTIES`), schema `SCHEMA_PROPERTIES`.

| Column | Type | Description |
|---|---|---|
| `PROPERTY_ID` | Long | Numeric property ID, to be used in tGoogleAnalytics4Input |
| `ACCOUNT_ID` | Long | ID of the account the property belongs to |
| `PROPERTY_NAME` | String | Resource name, for example `properties/310976591` |
| `PROPERTY_DISPLAY_NAME` | String | Name shown in Google Analytics |
| `PROPERTY_CREATED` | Date | Creation time |
| `PROPERTY_UPDATED` | Date | Time of the last change |
| `PROPERTY_EXPIRE_TIME` | Date | Time when a property in the trash is deleted finally. For normal properties `1970-01-01 00:00:00` (see [Known limitations](#known-limitations)). |
| `PROPERTY_SERVICE_LEVEL` | String | `GOOGLE_ANALYTICS_STANDARD`, `GOOGLE_ANALYTICS_360` or `SERVICE_LEVEL_UNSPECIFIED` |
| `PROPERTY_CURRENCY_CODE` | String | Currency of the property, for example `EUR` |

### Dimensions

Flow *Dimensions* (connector `DIMENSIONS`), schema `SCHEMA_DIMENSIONS`.

| Column | Type | Description |
|---|---|---|
| `PROPERTY_ID` | Long | `0` for standard dimensions, otherwise the property of the custom dimension |
| `API_NAME` | String | Name to use in tGoogleAnalytics4Input, for example `country` or `customEvent:shop_id` |
| `UI_NAME` | String | Name in the Google Analytics user interface |
| `CATEGORY` | String | Category, for example `Geography` |
| `DESCRIPTION` | String | Description |
| `DEPRECATED_API_NAMES` | String | Former names that still work, comma separated |
| `IS_CUSTOM` | Boolean | `true` for custom dimensions |

### Metrics

Flow *Metrics* (connector `METRICS`), schema `SCHEMA_METRICS`.

| Column | Type | Description |
|---|---|---|
| `PROPERTY_ID` | Long | `0` for standard metrics, otherwise the property of the custom metric |
| `API_NAME` | String | Name to use in tGoogleAnalytics4Input, for example `activeUsers` |
| `UI_NAME` | String | Name in the Google Analytics user interface |
| `CATEGORY` | String | Category |
| `EXPRESSION` | String | Formula of a derived metric, otherwise empty |
| `MEASUREMENT_UNIT` | String | Type of the value: `INTEGER`, `FLOAT`, `SECONDS`, `MILLISECONDS`, `MINUTES`, `HOURS`, `STANDARD`, `CURRENCY`, `FEET`, `MILES`, `METERS`, `KILOMETERS` |
| `DESCRIPTION` | String | Description |
| `DEPRECATED_API_NAMES` | String | Former names that still work, comma separated |
| `IS_CUSTOM` | Boolean | `true` for custom metrics |

A custom dimension or metric used in several properties is delivered once per property. The key of the dimension and metric flows is `PROPERTY_ID` + `API_NAME`.

Times are delivered with second precision in the time zone of the job's JVM.

## Requests, retries and error handling

Number of requests: 1 for the accounts, plus 1 per account for the properties, plus 1 + number of properties for the dimensions and metrics. After each step the component waits *Wait time (ms) between requests*.

- **Dimensions and metrics:** a failed request is retried up to 5 times with a wait of 1 s, 2 s, 4 s ..., if Google marks the error as retryable. Not retryable errors (for example permission denied) fail at once.
- **Accounts and properties:** the retry settings of the Google client library apply.
- Every error stops the job. `ERROR_MESSAGE` contains the message.

## Return values

| Return value | Type | Description |
|---|---|---|
| `ACCOUNTS_NB_LINE` | Integer | Number of delivered accounts |
| `PROPERTIES_NB_LINE` | Integer | Number of delivered properties |
| `DIMENSIONS_NB_LINE` | Integer | Number of delivered dimensions |
| `METRICS_NB_LINE` | Integer | Number of delivered metrics |
| `ERROR_MESSAGE` | String | Last error message |

A counter is `0` if its flow is not connected.

## Logging

The component logs with Log4j 2:

- **INFO:** every step, and every account, property, dimension and metric it reads (with name and display name). With many properties this produces many lines.
- **WARN:** every failed request
- **ERROR:** the final failure after all retries

## Scenarios

### Scenario 1: Show the metadata

The [quick start](#quick-start) job: all four flows into `tLogRow`. Use it to find the property IDs and the API names of the custom dimensions and metrics.

### Scenario 2: Store the metadata for metadata-driven reports

A job writes the four flows into tables (`ga4_meta_accounts`, `ga4_meta_properties`, `ga4_meta_dimensions`, `ga4_meta_metrics`) and runs regularly. Other jobs use these tables to check report definitions, to create report tables with the right column types (from `MEASUREMENT_UNIT`), or to translate API names into the names of the user interface. How this works together with tGoogleAnalytics4Input is shown in [Scenario 3 of tGoogleAnalytics4Input](https://github.com/jlolling/talendcomp_tGoogleAnalytics4Input/blob/master/doc/tGoogleAnalytics4Input.md#scenario-3-metadata-driven-reporting).

## Known limitations

- Accounts and properties in the trash are not listed. Therefore `ACCOUNT_IS_DELETED` is always `false`.
- Times that Google does not set are delivered as `1970-01-01 00:00:00` instead of `null` (mostly `PROPERTY_EXPIRE_TIME`).
- No *Die on Error* option; every error stops the job.
- Data streams, conversion events, audiences and other admin objects are not read.
- The Admin API and the Data API are used in version `v1beta`.

## Troubleshooting

| Symptom | Cause and solution |
|---|---|
| `Json credential file: ... cannot be read!` | Path wrong or file not readable for the job's user. |
| `PERMISSION_DENIED` | The Admin API or the Data API is not enabled in the Cloud project of the key file, or the service account has no access. |
| No accounts or fewer properties than expected | The service account sees only what it was added to in Google Analytics. |
| Custom dimension not in the flow | Custom definitions are delivered only with the ID of their property. Look for `IS_CUSTOM = true` and the right `PROPERTY_ID`. |
| Quota errors with many properties | Each property costs one request. Increase *Wait time (ms) between requests* or run the job less often. |
