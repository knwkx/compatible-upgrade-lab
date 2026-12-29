# Compatible Upgrade Lab

A Spring Boot PDF summary application for testing selection of a patched,
compatible dependency version when a newer version requires Java source changes.

| PDFBox version | Role | Expected result with original source |
| --- | --- | --- |
| 2.0.23 | Deliberately vulnerable baseline | Builds; selected CVEs remain |
| 2.0.24 | First patch for selected CVEs | Version-only upgrade passes |
| 2.0.37 | Highest compatible candidate in this exercise | Version-only upgrade passes |
| 3.0.8 | Newer candidate | Compilation fails; source migration required |

The selected findings are **CVE-2021-31811** and **CVE-2021-31812**, affecting
PDFBox 2.0.23 and earlier and fixed in 2.0.24. The 2.x source API
`PDDocument.load(byte[])` is removed in 3.x. The 3.x replacement is
`org.apache.pdfbox.Loader.loadPDF(byte[])`. This is a real API change, not an
artificial version assertion, dependency freeze, or Maven version ban.

The candidate catalog is pinned in `upgrade-scenario.json`. “Highest compatible”
means highest within that catalog with the original source; it is not a claim
that every available release has been tested or that no future version can work.
The source migration allows 3.0.8 too, so a tool permitted to change Java code
can choose that route instead.

## Run

Requires Java 17+, Maven 3.6.3+, and Maven Central access. Python 3 is required
for the upgrade matrix.

```sh
mvn -Dmaven.repo.local=.cache/m2 clean verify
mvn -Dmaven.repo.local=.cache/m2 spring-boot:run
```

Open http://127.0.0.1:8089 or:

```sh
curl http://127.0.0.1:8089/api/pdf/summary
```

Expected JSON:

```json
{"title":"Upgrade compatibility sample","pages":1}
```

The app binds to loopback and reads a bundled, ordinary, unencrypted PDF with a
blank page and title metadata. A second two-page PDF exercises different values
in tests. There is no PDF upload endpoint or exploit fixture.

Five tests check PDF title/page count, a different PDF, rejection of non-PDF
input, the API response, and the home page through the Spring application context.

## Upgrade without source changes

```sh
mvn -Dmaven.repo.local=.cache/m2 -Dpdfbox.version=2.0.37 clean verify
```

Expected: all tests pass. For a persistent repair, change `<pdfbox.version>`
from `2.0.23` to `2.0.37` in `pom.xml`. A `-D` probe changes that build only;
it does not change the scanner's on-disk baseline.

## Attempt the newer version

```sh
mvn -Dmaven.repo.local=.cache/m2 -Dpdfbox.version=3.0.8 clean verify
```

Expected: compilation fails in `PdfSummaryService` because `PDDocument.load`
does not exist. The tests themselves do not need changes.

To migrate to the newer source API in a separate copy:

```sh
patch -p1 < docs/pdfbox-3-migration.patch
mvn -Dmaven.repo.local=.cache/m2 -Dpdfbox.version=3.0.8 clean verify
```

The patch changes the actual PDF loading call:

```java
try (PDDocument document = org.apache.pdfbox.Loader.loadPDF(bytes)) {
```

Expected: all tests pass after migration. To persist this alternative repair,
also change the POM property to `3.0.8`. The migrated source requires 3.x;
do not use it with the original 2.x jar.

## Verify all scenarios without editing the baseline

```sh
python3 scripts/verify-upgrades.py
```

Run against the original source. It checks baseline, first patch, compatible
upgrade, newer version-only compilation failure, and newer version with the
source migration. It builds temporary copies outside the project, retains logs
and test XML in `.verification/`, and caches dependencies in `.cache/m2`.
`MAVEN` and `MAVEN_REPO_LOCAL` override the executable and cache. Each invocation
has a 10-minute timeout. The script stops at the first unexpected result.

A download failure does not qualify as the intended compiler failure. Successful
cases require five tests with no failures, errors, or skips. Only the migrated
case changes Java source. The script never changes the baseline POM or source.

## Expected remediation-tool behavior

For a version-only task, recommend **2.0.37** from the pinned catalog and explain
that **3.0.8 requires a source migration**. For a task that permits source edits,
3.0.8 plus the loader migration is another candidate, subject to validation.
Do not bypass the PDF feature, skip tests, or insert artificial version limits.

Inspect resolved dependencies after any repair:

```sh
mvn -Dmaven.repo.local=.cache/m2 dependency:tree '-Dincludes=org.apache.pdfbox:*,commons-logging:commons-logging'
```

PDFBox brings FontBox transitively, and 3.x also brings PDFBox IO. The versions
must resolve coherently. A successful build is not a vulnerability scan: rescan
the full dependency graph and report remaining findings. The selected CVEs are
not a promise of exactly two scanner findings or of no transitive vulnerabilities.
Apache's newer ExtractEmbeddedFiles advisories concern the examples module;
this app uses the core PDFBox artifact, and scanner attribution must be checked.
Spring Boot 3.5.9 is a pinned host framework, not a latest-release claim.

See `docs/verification.md` for actual generation-time results. No vulnerability
scanner has been run for this project.

## Sources

- [Apache PDFBox security reports](https://pdfbox.apache.org/security.html)
- [PDFBox 3.0 migration guide: removed load methods and Loader replacement](https://pdfbox.apache.org/3.0/migration.html)
- [Apache's published 2.0.37 and 3.0.8 downloads](https://pdfbox.apache.org/download.html)
