"""Gate on real command output, not just process startup. Works with JAR or installed command."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

from package import ROOT, VER


def check(command, examples, native=False):
    with tempfile.TemporaryDirectory(prefix="origin sieve smoke ") as scratch:
        cwd = Path(scratch)
        env = os.environ.copy()
        if native:
            # Fail any launcher that accidentally invokes a PATH java instead of the bundled JVM.
            guard = cwd / "external-java-blocked"
            guard.mkdir()
            for name, body in [("java", "#!/bin/sh\nexit 93\n"), ("java.cmd", "@exit /b 93\r\n")]:
                trap = guard / name
                trap.write_text(body, encoding="ascii")
                trap.chmod(0o755)
            env["JAVA_HOME"] = str(guard / "no-jdk-installed")
            env["PATH"] = str(guard) + os.pathsep + env["PATH"]
        version = subprocess.run(command + ["--version"], cwd=cwd, env=env, capture_output=True, text=True, check=True)
        assert f"origin-sieve {VER} " in version.stdout, version.stdout
        for case, code, result in [("after", 0, "OK"), ("drift", 1, "RULE_FAILED"), ("missing", 2, "UNKNOWN")]:
            args = command + ["compare", str(examples / "before.json"), str(examples / (case + ".json"))]
            p = subprocess.run(args, env=env, cwd=cwd, capture_output=True, text=True, encoding="utf-8")
            assert p.returncode == code, (case, p.returncode, p.stdout, p.stderr)
            report = json.loads(p.stdout)
            assert (report["schemaVersion"], report["result"]) == (1, result), report
            if case == "drift":
                row = next(r for r in report["rows"] if r["key"] == "demo.mode")
                assert (row["status"], row["valueChanged"], row["after"]["winner"]["source"], row["rule"]["result"]) == ("SOURCE_CHANGED", False, "env", "FAIL"), row
            if case == "missing":
                assert report["code"] == "MISSING_REQUIRED_FILE", report
            print(f"{case}: {result} (exit {code})")


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__)
    group = ap.add_mutually_exclusive_group(required=True)
    group.add_argument("--jar", type=Path)
    group.add_argument("--installed", type=Path)
    ap.add_argument("--examples-zip", type=Path)
    args = ap.parse_args()
    command = ["java", "-jar", str(args.jar.resolve())] if args.jar else [str(args.installed.resolve())]
    with tempfile.TemporaryDirectory(prefix="origin sieve fixtures ") as tmp:
        examples = ROOT / "examples"
        if args.examples_zip:
            with zipfile.ZipFile(args.examples_zip) as z:
                z.extractall(tmp)
            examples = Path(tmp) / "examples"
        check(command, examples.resolve(), native=args.installed is not None)
