# Generation verification

- Maven POM XML, scenario JSON, and Python verifier syntax: passed static checks.
- Baseline version alignment, five-test count, and migration source anchor: checked.
- Both PDF fixture cross-reference tables and object offsets: structurally checked.
- Migration patch: `patch --dry-run -p1` passed.
- Full matrix attempted using `python3 scripts/verify-upgrades.py`.
- Baseline blocked before compilation: Maven could not resolve
  `repo.maven.apache.org`; Spring Boot parent 3.5.9 was not cached.
- Java compilation, five functional tests, version-only repairs, expected 3.x
  compiler failure, and migrated 3.x build: **not locally verified**.
- The verifier stopped at the blocked baseline; later scenarios were not run.
- No vulnerability scanner was run.

Ignored local evidence: `.verification/baseline.log` and `.verification/summary.txt`.
Run the matrix with Maven Central access to establish compatibility results.
Apache documents the selected CVE fixes and API removal, but those references do
not replace executing this project's tests or scanning the resolved graph.
