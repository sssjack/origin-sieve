#!/usr/bin/env python3
"""Offline black-box acceptance checks. Run after packaging with a matching JDK on PATH."""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile

SENTINEL = "SYNTHETIC_ONLY_AZALEA_42"
KEY = "demo.region"
QA_DIR = Path(__file__).resolve().parent


def assert_eq(got, want, note):
    if got != want:
        raise AssertionError(f"{note}: expected {want!r}, got {got!r}")


class Harness:
    def __init__(self, work, jar):
        self.root = work / "fixture"; self.root.mkdir()
        self.classes = work / "reference"; self.classes.mkdir()
        self.jar = work / "snapshot.jar"
        shutil.copyfile(jar, self.jar)
        self.passed = []
        self.failures = []
        self.env = {k: os.environ[k] for k in ("PATH", "JAVA_HOME", "SystemRoot", "TEMP", "TMP", "TMPDIR", "LANG") if k in os.environ}
        self.java = shutil.which("java")
        self.javac = shutil.which("javac")
        if not (self.javac and self.java):
            raise RuntimeError("Place JDK 17+ java and javac on PATH.")
        self.run([self.javac, "-cp", str(self.jar), "-d", str(self.classes), str(QA_DIR / "BootReference.java")], check=True)

    def run(self, cmd, env=None, check=False):
        return subprocess.run(cmd, cwd=self.root, env=env or self.env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=35, check=check)

    def write(self, name, text):
        p = self.root / name; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(text, encoding="utf-8")

    def manifest(self, files=None, watch=None, **more):
        return dict(files=files or ["base.properties"], watch=watch or [KEY], **more)

    def cli(self, before, after=None, rc=0, host=None, jvm=(), before_name="before.json"):
        def raw(m):
            return m if isinstance(m, str) else json.dumps(m)
        self.write("before.json", raw(before)); self.write("after.json", raw(before if after is None else after))
        p = self.run([self.java, *jvm, "-jar", str(self.jar), "compare", before_name, "after.json"], env=dict(self.env, **(host or {})))
        if SENTINEL in p.stdout + p.stderr or str(self.root) in p.stdout + p.stderr:
            raise AssertionError("Diagnostic leaked the synthetic value or absolute fixture path.")
        assert_eq(p.returncode, rc, "exit status")
        payload = json.loads(p.stdout)
        assert_eq((payload["schemaVersion"], payload["result"]), (1, ["OK", "RULE_FAILED", "UNKNOWN"][rc]), "schema/result")
        return payload

    def oracle(self, spec, key=KEY):
        args = ["--spring.config.location=" + ",".join((self.root / f).as_uri() for f in spec["files"])]
        if spec.get("profiles"):
            args += ["--spring.profiles.active=" + ",".join(spec["profiles"])]
        args += [f"--{k}={v}" for k, v in spec.get("cli", {}).items()]
        p = self.run([self.java, "-Dfile.encoding=UTF-8", "-cp", os.pathsep.join([str(self.classes), str(self.jar)]), "BootReference", str(self.root), key, *args], env=dict(self.env, **spec.get("env", {})))
        if p.returncode:
            raise AssertionError("Reference application failed to launch: " + p.stderr.splitlines()[-1])
        return json.loads(next(line[len("ORACLE="):] for line in p.stdout.splitlines() if line.startswith("ORACLE=")))

    def case(self, name, fun):
        try:
            fun(); self.passed.append(name); print("PASS", name, flush=True)
        except Exception as e:
            self.failures.append(name); print("FAIL", name, str(e), flush=True)

    def checks(self):
        self.write("base.properties", "demo.region=west\ndemo.token=" + SENTINEL + "\ndemo.remove=old\ndemo.both=old\n")
        self.write("next/base.properties", "demo.region=west\ndemo.token=" + SENTINEL + "\ndemo.add=new\ndemo.both=new\n")
        def transitions():
            keys = sorted([KEY, "demo.token", "demo.remove", "demo.both", "demo.add", "demo.none"])
            a = self.manifest(watch=keys)
            b = self.manifest(["next/base.properties"], keys, env={"DEMO_REGION": "west"}, expect={KEY: "file:base.properties", "demo.none": "env"})
            rows = {r["key"]:r for r in self.cli(a, b, rc=1)["rows"]}
            status = {k:(r["status"],r["valueChanged"],r["winnerChanged"]) for k,r in rows.items()}
            assert_eq(status, {KEY:("SOURCE_CHANGED", False, True), "demo.token":("SOURCE_CHANGED",False,True), "demo.remove":("REMOVED",True,True), "demo.both":("VALUE_AND_SOURCE_CHANGED",True,True), "demo.add":("ADDED",True,True), "demo.none":("ABSENT",False,False)}, "transition matrix")
            assert_eq(rows[KEY]["rule"], {"expected":"file:base.properties","actual":"env","result":"FAIL"}, "source policy")
            assert_eq([s["source"] for s in rows[KEY]["after"]["shadowed"]], ["file:next/base.properties"], "shadow chain")
            assert_eq(rows["demo.none"]["rule"]["result"], "FAIL", "missing key cannot pass expectation")
        self.case("status matrix, same text/different owner, shadowed evidence and policies", transitions)

        def isolated():
            a = self.manifest(watch=["demo.ambient", KEY], env={"DEMO_REGION":"east"})
            b = self.manifest(watch=[KEY, "demo.ambient"], env={"DEMO_REGION":"changed"}, expect={KEY:"env"})
            rows = {r["key"]:r for r in self.cli(a,b,host={"DEMO_AMBIENT":SENTINEL, "DEMO_REGION":"host-only"})["rows"]}
            assert_eq(rows["demo.ambient"]["status"],"ABSENT","host environment isolation")
            assert_eq((rows[KEY]["status"],rows[KEY]["rule"]["result"]), ("VALUE_CHANGED","PASS"),"same owner; new value")
        self.case("host environment excluded and same-owner change does not fail policy", isolated)

        def jvm_isolation():
            spec = self.manifest(watch=["demo.jvm", KEY])
            rows = {r["key"]:r for r in self.cli(spec, jvm=["-Ddemo.jvm="+SENTINEL,"-Ddemo.region=not-declared"])["rows"]}
            assert_eq(rows["demo.jvm"]["status"], "ABSENT", "host JVM property must not become a launch input")
            assert_eq(rows[KEY]["after"]["winner"]["source"], "file:base.properties", "host JVM property must not shadow a staged file")
        self.case("ambient JVM system properties are excluded", jvm_isolation)

        def shadow_only():
            a = self.manifest(cli={KEY:"pinned"})
            b = self.manifest(cli={KEY:"pinned"},env={"DEMO_REGION": "shadowed"})
            row = self.cli(a,b)["rows"][0]
            assert_eq(row["status"],"UNCHANGED","unchanged winner and text; shadow-only change is not a failed gate")
            assert_eq(([s["source"] for s in row["before"]["shadowed"]],[s["source"] for s in row["after"]["shadowed"]]),(["file:base.properties"],["env","file:base.properties"]),"shadow history remains available")
        self.case("shadow-only changes retain evidence without claiming winner drift",shadow_only)

        self.write("yaml/base.yml", "demo:\n  region: base\n---\nspring.config.activate.on-profile: red\ndemo.region: red-doc\n")
        self.write("yaml/base-red.yml", "demo.region: red-file\n")
        self.write("yaml/base-blue.yml", "# line 2\ndemo.region: blue-file\n")
        self.write("imports/app.properties", "spring.config.import=pieces/extra.yml\ndemo.region=app\n")
        self.write("imports/pieces/extra.yml", "demo:\n  region: imported\n")
        self.write("imports/pieces/extra-red.yml", "demo.region: imported-red\n")
        self.write("format/base.yml", "demo.region: yaml\n")
        self.write("format/base.properties", "demo.region=properties\n")
        self.write("syntax.properties", "demo.paymentTimeout=1941\ndemo.unicode=\\u4e2d\\u6587\ndemo.continued=one\\\n  two\n")
        self.write("docs.yml", "demo.region: base\n---\nspring.config.activate.on-profile: red\ndemo.region: base\n")

        def parity(title, a, b, key=KEY, values=None):
            def check():
                row = self.cli(a,b)["rows"][0]
                left,right = self.oracle(a,key),self.oracle(b,key)
                for side, ref in (("before",left),("after",right)):
                    ev=row[side]; chain=([ev["winner"]] if ev["winner"] else [])+ev["shadowed"]
                    assert_eq(chain,ref["sites"],f"{side} source, line, document and shadow order vs real Boot")
                assert_eq(row["valueChanged"],left["value"] != right["value"],"effective text comparison vs real Boot")
                if values is not None:
                    assert_eq((left["value"], right["value"]),values,"fixture oracle sanity")
            self.case(title, check)

        parity("real Boot: profile order, YAML documents, sibling profiles", self.manifest(["yaml/base.yml"],profiles=["red","blue"]),self.manifest(["yaml/base.yml"],profiles=["blue","red"]),values=("blue-file","red-file"))
        parity("real Boot: profile document handoff with identical text",self.manifest(["docs.yml"]),self.manifest(["docs.yml"],profiles=["red"]),values=("base","base"))
        parity("real Boot: nested relative import and imported profile variant",self.manifest(["imports/app.properties"]),self.manifest(["imports/app.properties"],profiles=["red"]),values=("imported","imported-red"))
        parity("real Boot: explicit file order, properties vs YAML",self.manifest(["format/base.yml","format/base.properties"]),self.manifest(["format/base.properties","format/base.yml"]),values=("properties","yaml"))
        parity("real Boot: file camel case, canonical dash, relaxed environment, CLI", self.manifest(["syntax.properties"],["demo.payment-timeout"],env={"DEMO_PAYMENTTIMEOUT":"1941"}), self.manifest(["syntax.properties"],["demo.payment-timeout"],env={"DEMO_PAYMENTTIMEOUT":"1941"},cli={"demo.payment-timeout":"123"}), "demo.payment-timeout", ("1941","123"))
        parity("real Boot: Java property unicode escape", self.manifest(["syntax.properties"],["demo.unicode"]), self.manifest(["syntax.properties"],["demo.unicode"],cli={"demo.unicode":"中文"}), "demo.unicode", ("中文","中文"))
        parity("real Boot: Java property continuation", self.manifest(["syntax.properties"],["demo.continued"]), self.manifest(["syntax.properties"],["demo.continued"],cli={"demo.continued":"onetwo"}), "demo.continued", ("onetwo","onetwo"))

        self.write("duplicates.properties", "demo.region=first\ndemo.region=last\n")
        parity("real Boot: duplicate Java properties keep the effective entry and line", self.manifest(["duplicates.properties"]), self.manifest(["duplicates.properties"],cli={KEY:"last"}), values=("last","last"))
        self.write("default.properties", "demo.region=base\n")
        self.write("default-default.properties", "demo.region=default-profile\n")
        parity("real Boot: implicit default profile and explicitly named profile",self.manifest(["default.properties"]),self.manifest(["default.properties"],profiles=["prod"]),values=("default-profile","base"))
        
        def unknown(name, manifest, code=None):
            def check():
                out = self.cli(manifest,rc=2)
                if code: assert_eq(out.get("code"),code,"error classification")
                assert_eq("rows" in out,False,"no partial trustworthy rows on uncertainty")
            self.case(name,check)
        unknown("required file after optional missing file",self.manifest(["optional:missing.properties","also-missing.properties"]),"MISSING_REQUIRED_FILE")
        self.case("optional missing file does not cancel other valid evidence",lambda: self.cli(self.manifest(["optional:missing.properties","base.properties"])))
        unknown("strict unknown manifest field",self.manifest(future=SENTINEL),"UNKNOWN_MANIFEST_FIELD")
        unknown("duplicate manifest member", '{"files":["base.properties"],"watch":["demo.region"],"watch":["demo.other"]}',"DUPLICATE_FIELD")
        unknown("reject parent paths",self.manifest(["../outside.properties"]),"UNSUPPORTED_LOCATION")
        self.write("remote.properties","spring.config.import=configserver:invalid\n")
        unknown("reject remote import (no networking needed)", self.manifest(["remote.properties"]),"UNSUPPORTED_LOCATION")
        self.write("required-import.properties","spring.config.import=missing-import.properties\n")
        unknown("reject missing required import", self.manifest(["required-import.properties"]),"MISSING_REQUIRED_FILE")
        self.write("optional-import.properties","spring.config.import=optional:missing-import.properties\ndemo.region=ok\n")
        self.case("optional local import is allowed",lambda: self.cli(self.manifest(["optional-import.properties"])))
        self.write("expr.properties", "unwatched.prop=${"+SENTINEL+"}\n")
        unknown("unmodeled interpolation fails closed even on unwatched key",self.manifest(["expr.properties"]),"UNSUPPORTED_EXPRESSION")
        self.write("unexpected.properties","spring.config.on-not-found=ignore\n")
        unknown("cannot globally suppress missing files",self.manifest(["unexpected.properties"]),"UNSUPPORTED_SETTING")
        unknown("reject routing override in supplied environment",self.manifest(env={"SPRING_CONFIG_NAME":SENTINEL}),"UNSUPPORTED_SETTING")
        self.write("invalid.yml", "demo: [unterminated-"+SENTINEL+"\n")
        unknown("invalid YAML diagnostics omit original contents", self.manifest(["invalid.yml"]))
        self.write("anchor.yml","demo:\n  source: &one "+SENTINEL+"\n  region: *one\n")
        unknown("unsupported YAML alias refused", self.manifest(["anchor.yml"]),"UNSUPPORTED_YAML")
        self.write("duplicate.yml", "demo:\n  region: one\n  region: two\n")
        unknown("duplicate YAML mapping key fails closed",self.manifest(["duplicate.yml"]))
        self.write("route-guard.yml","spring:\n  profiles:\n    group:\n      prod: one,two\n")
        unknown("unexpected profile-group bootstrap settings are not modeled",self.manifest(["route-guard.yml"]),"UNSUPPORTED_SETTING")
        self.write("large.properties", "a" * (1024 * 1024 + 1))
        unknown("oversized local configuration fails closed",self.manifest(["large.properties"]),"INPUT_LIMIT")
        def watch_mismatch():
            d=self.cli(self.manifest(),self.manifest(watch=["other.key"]),rc=2)
            assert_eq((d["code"],d["side"]),("WATCH_SET_MISMATCH","comparison"),"do not silently compare disjoint keys")
        self.case("mismatched watch keys produce Unknown",watch_mismatch)
        unknown("platform-derived Cloud Foundry properties are not modeled",self.manifest(env={"VCAP_APPLICATION":'{"name":"fixture"}'}),"UNSUPPORTED_SETTING")
        unknown("reject nonportable Windows device name on all platforms",self.manifest(["AUX.properties"]),"UNSUPPORTED_LOCATION")
        self.write("aggregate.yml","demo:\n  values:\n    - red\n    - blue\n")
        unknown("aggregate-only key cannot be classified as an absent scalar",self.manifest(["aggregate.yml"],["demo.values"]),"UNSUPPORTED_NONSCALAR")
        try:
            (self.root / "via-link.properties").symlink_to(self.root / "base.properties")
        except OSError:
            print("SKIP synthetic symlink: OS declined symlink creation", flush=True)
        else:
            unknown("symlink rejected before loading supplied synthetic fixture",self.manifest(["via-link.properties"]),"SYMLINK_NOT_SUPPORTED")
            (self.root / "linked-manifest.json").symlink_to(self.root / "before.json")
            def manifest_symlink():
                d=self.cli(self.manifest(),rc=2,before_name="linked-manifest.json")
                assert_eq(d.get("code"),"SYMLINK_NOT_SUPPORTED","do not follow manifest symlinks")
            self.case("explicit symlink manifest fails closed",manifest_symlink)


def main():
    ap=argparse.ArgumentParser(description=__doc__); ap.add_argument("jar",type=Path); args=ap.parse_args()
    with tempfile.TemporaryDirectory(prefix="origin-sieve-acceptance-") as tmp:
        h=Harness(Path(tmp),args.jar.resolve(strict=True)); h.checks()
        print(f"{len(h.passed)} passed; {len(h.failures)} failed")
        return int(bool(h.failures))

if __name__=="__main__":
    sys.exit(main())
