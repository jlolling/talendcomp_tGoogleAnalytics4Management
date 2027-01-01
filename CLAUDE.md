# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Talend component tGoogleAnalytics4Management: reads GA4 account/property metadata via the Admin API.
User-facing behaviour and parameters are described in the manual `doc/tGoogleAnalytics4Management.md` (linked from `README.md`). Update it when a parameter, a flow column or behaviour changes; the "Applies to" line names the version.

## Build

```bash
mvn clean install                      # test, assemble component(s), copy them to ${custom_component_folder}
mvn test -Dtest=SomeTest#someMethod   # single test class or method
```

Java 17 (`release` in the compiler plugin; needs Talend 8 or Talaxie); `cimt-talendcomp-maven-plugin` 5.2.1: the components are assembled in the phase `install`, `mvn package` only builds the jar. `custom_component_folder` is defined in `~/.m2/settings.xml`.

Tests: `TestGoogleAnalyticsManagement` sends real requests to the GA4 Admin and Data API with `credential.file` from `~/ga4_input_test.properties` (shared with tGoogleAnalytics4Input; or `-Dga4.test.properties=...`); without the file it is skipped.

## Structure

- `src/main/java` (`de.jlo.talendcomp.google.analytics.ga4.manage`): the runtime library. Generated job code calls these classes by fully qualified name.
  - `v1.GoogleAnalyticsManagement`: reads accounts and properties (Admin API) and the metadata (Data API `getMetadata`: property `0` for the standard dimensions and metrics, then the custom ones per property), then delivers all four flows in one loop by index.
  - `*Wrapper` classes map the API objects to the flow columns.
- The `_begin.javajet` reads the parameters by their names in `_java.xml` (for example `__WAIT_TIME_BETWEEN_REQUESTS__`). A wrong name yields an empty value without an error, so check the names when adding or renaming a parameter.
- Code differs from tGoogleAnalytics4Input (own copies of `GoogleAnalyticsBase` and `Util` in another package); a fix there may be needed here too.
- `src/main/components/<Name>/`: `<Name>_java.xml` (descriptor), `*.javajet` (code-generation templates), `<Name>_messages.properties` (labels, `LONG_NAME` required) and the icon. A parameter change usually touches all three plus the library.
- Generated at `install`, do not hand-edit: the `<IMPORTS>` block and HEADER `VERSION`/`RELEASE_DATE` in `_java.xml`, and jars in the component folders. Bump the version in `pom.xml`.
