#!/usr/bin/env python3
"""Verify a compatible repair and a newer source-breaking upgrade in isolated copies."""
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
LOGS = ROOT / ".verification"
REPO = Path(os.environ.get("MAVEN_REPO_LOCAL", str(ROOT / ".cache/m2"))).resolve()
MAVEN = os.environ.get("MAVEN", "mvn")
OLD = "PDDocument.load(bytes)"
NEW = "org.apache.pdfbox.Loader.loadPDF(bytes)"
CASES = [
    ("baseline", "2.0.23", False, "success"),
    ("first-patched", "2.0.24", False, "success"),
    ("compatible-upgrade", "2.0.37", False, "success"),
    ("newer-version-only", "3.0.8", False, "compile-failure"),
    ("newer-with-source-migration", "3.0.8", True, "success"),
]


def main():
    LOGS.mkdir(exist_ok=True)
    REPO.mkdir(parents=True, exist_ok=True)
    results = []
    for name, version, migrate, expected in CASES:
        with tempfile.TemporaryDirectory(prefix="compatible-upgrade-") as directory:
            project = Path(directory)
            shutil.copy2(ROOT / "pom.xml", project / "pom.xml")
            shutil.copytree(ROOT / "src", project / "src")
            if migrate:
                source = project / "src/main/java/com/example/compatiblelab/PdfSummaryService.java"
                text = source.read_text()
                if text.count(OLD) != 1:
                    raise RuntimeError("Expected one original PDF loading call")
                source.write_text(text.replace(OLD, NEW))
            command = [MAVEN, "-B", "-ntp", f"-Dmaven.repo.local={REPO}",
                       f"-Dpdfbox.version={version}", "clean", "verify"]
            log = LOGS / f"{name}.log"
            print(f"Running {name} with PDFBox {version}: {log}", flush=True)
            try:
                with log.open("w") as output:
                    result = subprocess.run(command, cwd=project, stdout=output,
                                            stderr=subprocess.STDOUT, timeout=600)
            except (OSError, subprocess.TimeoutExpired) as error:
                print(f"BLOCKED: {error}", file=sys.stderr)
                return 1
            output = log.read_text()
            reports = list((project / "target/surefire-reports").glob("TEST-*.xml"))
            if expected == "compile-failure":
                passed = (result.returncode != 0 and "COMPILATION ERROR" in output
                          and "PdfSummaryService.java" in output
                          and "cannot find symbol" in output
                          and "load(byte[])" in output
                          and "org.apache.pdfbox.pdmodel.PDDocument" in output)
            else:
                suites = [ET.parse(path).getroot() for path in reports]
                tests = sum(int(suite.get("tests", "0")) for suite in suites)
                problems = sum(int(suite.get(key, "0")) for suite in suites
                               for key in ("failures", "errors", "skipped"))
                passed = (result.returncode == 0 and tests >= 5 and problems == 0
                          and "BUILD SUCCESS" in output)
            if reports:
                destination = LOGS / name
                destination.mkdir(exist_ok=True)
                for report in reports:
                    shutil.copy2(report, destination / report.name)
            results.append((name, passed))
            print(f"{'PASS' if passed else 'FAIL'}: {name}", flush=True)
            if not passed:
                print(output[-4000:], file=sys.stderr)
                break
    summary = "\n".join(f"{'PASS' if passed else 'FAIL'} {name}" for name, passed in results) + "\n"
    (LOGS / "summary.txt").write_text(summary)
    return 0 if len(results) == len(CASES) and all(passed for _, passed in results) else 1


if __name__ == "__main__":
    sys.exit(main())
