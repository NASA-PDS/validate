# Feature files are named after the version currently under development in
# pom.xml's <version> (the "-SNAPSHOT" version), not the last released
# version. For example, this file was created while pom.xml had
# <version>5.1.0-SNAPSHOT</version>, immediately after v5.0.0 shipped. New
# test scenarios go in the feature file matching the CURRENT pom.xml
# version; do not add them to a file named after a version that has already
# been released.
Feature: 5.1.x
  Scenario Outline: NASA-PDS/validate#<issueNumber>-<subtest>
    Given validate issue <issueNumber>, test <subtest>, and test data at <datasrc>
    When execute validate with <args>
    Then compare to the expected outcome <expectation>.
    @5.1.x
    Examples:
      | issueNumber | subtest | datasrc | args | expectation |
#begin

# github89: a missing table data file must not suppress content checks for later tables in the label.
| 89 | 1 | "github89" | "--skip-context-validation --schema src/test/resources/github1542/PDS4_PDS_1Q00.xsd --schematron src/test/resources/github1542/PDS4_PDS_1Q00.sch -t {datasrc}/two_tables.xml" | "summary:totalErrors=2,summary:productValidation:failed=1,summary:messageTypes:error.label.missing_file=1,summary:messageTypes:error.table.field_value_data_type_mismatch=1" |

# github1696: directory_path_name with a trailing slash caused File/Document_File references
# to be registered with a doubled path separator, so the crawled on-disk file never matched
# the registered reference and was spuriously flagged as unreferenced.
| 1696 | 1 | "github1696" | "-R pds4.collection --skip-context-validation -t {datasrc}/collection_1696.xml" |  |

# github1698: a Document_File declared as "PDF" (not "PDF/A") must not be checked for PDF/A conformance
| 1698 | 1 | "github1698" | "--skip-context-validation -t {datasrc}/artemis2_lunar_targeting_package.xml" | "summary:productValidation:passed=1,summary:totalErrors=0,summary:totalWarnings=0" |

# github150: resolve both local resources from the configured catalog list, ignoring blank entries.
| 150 | 1 | "github150" | "--skip-context-validation -t {datasrc}/bundle_catalog_test.xml -c {datasrc}/valid.conf" | "exitCode=0,summary:productValidation:passed=1" |
# A command-line catalog takes precedence regardless of the position of the configuration flag.
| 150 | 2 | "github150" | "--skip-context-validation -t {datasrc}/bundle_catalog_test.xml -c {datasrc}/overridden.conf -C src/test/resources/github150/schema-catalog.xml src/test/resources/github150/schematron-catalog.xml" | "exitCode=0,summary:productValidation:passed=1" |
| 150 | 3 | "github150" | "--skip-context-validation -t {datasrc}/bundle_catalog_test.xml --catalog src/test/resources/github150/schema-catalog.xml src/test/resources/github150/schematron-catalog.xml --config {datasrc}/overridden.conf" | "exitCode=0,summary:productValidation:passed=1" |
# github1713: --max-similar-warnings limits repeated warnings of the same type per product and
# adds a summary entry with the number omitted. Reuses the 6 repeated warnings from github785.
| 1713 | 1 | "github785" | "--skip-context-validation --max-similar-warnings 2 -t {datasrc}/00038_FGM_RTN.xml" | "summary:totalWarnings=3,summary:messageTypes:warning.table.field_value_out_of_special_constant_min_max_range=3" |
| 1713 | 2 | "github785" | "--skip-context-validation --max-similar-warnings 10 -t {datasrc}/00038_FGM_RTN.xml" | "summary:totalWarnings=6,summary:messageTypes:warning.table.field_value_out_of_special_constant_min_max_range=6" |

#end
