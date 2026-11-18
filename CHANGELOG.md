# Changelog

All notable changes to this project will be documented in this file.

## 5.0.3 - Unreleased

- Describe the STRUCTURED and FLAT format as a JSON Schema (`WebTemplate.getStructuredJsonSchema`, `WebTemplate.getFlatJsonSchema`), RM attributes included

## 5.0.2 - 2026-11-11

- Preserve event and history attributes regardless of STRUCTURED key order
- Preserve external value set for coded text with limit to list off

## 5.0.1 - 2026-10-27

- Upgrade ehr-common to 5.0.1

## 5.0.0 - 2026-10-13

- Preserve the external value set for coded text when restricting it to a list
- Add support for missing fields when doing conversion between formats


## 4.3.6 - 2026-10-05

- Upgrade ehr-common to 4.3.4

## 4.3.5 - 2026-10-05

- Increase dokka version to 1.9.20

## 4.3.4 - 2026-10-05

- Normalize duration values when converting to a COMPOSITION

## 4.3.3 - 2026-07-16

- Upgrade ehr-common to 4.3.3

## 4.3.2 - 2026-05-08

- Upgrade ehr-common to 4.3.2

## 4.3.1 - 2026-03-10

- Upgrade ehr-common to 4.3.1

## 4.3.0 - 2026-01-21

- Update dependency of ehr-common to 4.3.0
- Make ConversionException messages less specific (more accurate)
- Always output history_origin for Observations
- Fix Proportion conversion not to override denominator when type is not percent

## 4.2.1 - 2025-10-10

- Update dependency of ehr-common to 4.2.1
- Change INSTRUCTION_DETAILS processing so that activity_id is retained intact if it is present, and a generated activity_id always contains the name predicate

## 4.2.0 - 2025-09-23

- Update dependency of ehr-common to 4.2.0

## 4.1.2 - 2025-07-22

- Fix empty `DV_CODED_TEXT` labels

## 4.1.1 - 2025-05-30

- `NameAndNodeMatchingPathValueExtractor` cache optimization

## 4.1.0 - 2025-04-28

- Omit text_value for DV_CODED_TEXT when DV_TEXT and DV_CODED_TEXT are both modeled

## 4.0.7 - 2025-02-06

- Fix `_raw` RM json conversion
- Fix an issue of defaults not being applied in some edge cases

## 4.0.6 - 2025-02-06

- Release was not published

## 4.0.5 - 2024-11-25

- Add support for composition filtering by path

## 4.0.4 - 2024-10-11

- Update dependency of ehr-common to 4.0.4
- Fix an issue that ELEMENT including DATA_VALUE was created for WebTemplate input even if the ELEMENT already existed
- Fix an issue that `ctx` value could not be null

## 4.0.3 - 2024-08-15

- Update dependency of ehr-common to 4.0.3

## 4.0.2 - 2024-05-28

- Update dependency of ehr-common to 4.0.2

## 4.0.1 - 2024-05-23

- Fix `feeder_audit/originating_system_audit/time` handling in FLAT format input
- Fix Null Pointer Exception when a multiple-occurrence Locatable has a null name
- Add support for GENERIC_ENTRY conversion

## 4.0.0 - 2024-02-15

- Initial 4.0.x version based on 3.2.6
- Java 17 supported and required
- Based on Kotlin 1.9.20
- Support for `|formatting` attribute on DV_TEXT and DV_CODED_TEXT

## 3.2.9 - 2024-09-20

- Fix an issue that ELEMENT including DATA_VALUE was created for WebTemplate input even if the ELEMENT already existed
- Fix an issue that `ctx` value could not be null

## 3.2.8 - 2024-05-23

- Add support for GENERIC_ENTRY conversion

## 3.2.7 - 2024-03-29

- Fix `feeder_audit/originating_system_audit/time` handling in FLAT format input
- Fix Null Pointer Exception when a multiple-occurrence Locatable has a null name

## 3.2.6 - 2024-02-12

- Fix DV_PROPORTION conversion to ignore values with null numerator

## 3.2.5 - 2023-09-20

- Fix ctx/action_time to fall back to ctx/time (instead of current time)
- Fix DV_ORDINAL and DV_SCALE conversion to support templates without value list constraints
- Update dependencies versions due to regular security updates

## 3.2.4 - 2023-06-20

- Increase dependencies versions (commons-io, jackson, kotlin)

## 3.2.3 - 2023-04-07

- Bump ehr-common dependency version to 3.2.2

## 3.2.2 - 2023-02-15

- Fix issue that participation_function attribute was not handled correctly if participation_id attribute was not present

## 3.2.1 - 2022-12-22

- Add possibility to have transient attributes
- Bump jackson dependencies version to 2.13.4
- Open web template functions for external usage
- Allow null values to be passed to builders' "with" methods
- Bump ehr-common dependency version to 3.2.1

## 3.2.0 - 2022-06-23

- Bump ehr-common dependency version to 3.2.0
- Apply changes from 3.1 branch

## 3.1.13 - 2023-06-20

- Increase dependencies versions (commons-io, jackson, kotlin)

## 3.1.12 - 2023-02-15

- Fix issue that participation_function attribute was not handled correctly if participation_id attribute was not present

## 3.1.11 - 2022-12-21

- Allow null values to be passed to builders' "with" methods

## 3.1.10 - 2022-12-01

- Open web template functions for external usage

## 3.1.9 - 2022-10-28

- Bump ehr-common dependency version to 3.1.7
- Bump jackson dependencies version to 2.13.4

## 3.1.8 - 2022-10-28

- Bump ehr-common dependency version to 3.1.5

## 3.1.7 - 2022-10-13

- Add possibility to have transient attributes

## 3.1.6 - 2022-06-13

- Add the possibility to copy ConversionContext with a different web template or AQL path
- Coded texts fields with local (template) terminology can't be created without a value through web templates

## 3.1.5 - 2022-04-07

- Add possibility to add other details to web template

## 3.1.4 - 2022-01-27

- Bump ehr-common dependency version to 3.1.4
- Deprecate LocaleBasedValueConverter

## 3.1.3 - 2021-12-06

- Bump ehr-common dependency version to 3.1.3

## 3.1.2 - 2021-10-29

- Bump ehr-common dependency version to 3.1.2

## 3.1.1 - 2021-11-26

- Bump Kotlin dependencies to 1.5.31
- Bump Jackson dependencies to 2.13.0
- Fix an issue that feeder system audit was stored in the originating system audit when the composition was converted from the STRUCTURED or FLAT format
- Fix timezone issue in tests

## 3.1.0 - 2021-10-29

- Initial release
