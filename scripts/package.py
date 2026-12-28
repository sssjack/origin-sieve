"""Package verified Maven outputs. Requires JAVA_HOME set to the JDK pinned in runtime.py."""
import argparse
from pathlib import Path
import os
import platform
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

from runtime import BASE, LOCK, VERSION as JDK_VERSION, sha256, target

ROOT = Path(__file__).resolve().parents[1]
VER = ET.parse(ROOT / "pom.xml").getroot().findtext("{*}version")
if not re.fullmatch(r"\d+\.\d+\.\d+", VER):
    raise ValueError("A stable x.y.z Maven project version is required")
PREFIX = f"origin-sieve-{VER}"
EXT = {"linux-x64": "deb", "macos-arm64": "pkg", "macos-x64": "pkg", "windows-x64": "msi"}
# JARs without license files are explicitly audited and version-locked. A changed
# or new notice-less artifact must be reviewed, rather than silently relicensed.
APACHE = {
    "gson-2.14.0.jar": "https://github.com/google/gson",
    "error_prone_annotations-2.48.0.jar": "https://github.com/google/error-prone",
    "jspecify-1.0.1.jar": "https://github.com/jspecify/jspecify",
    "snakeyaml-2.7.jar": "https://codeberg.org/snakeyaml/snakeyaml",
}
MODULES = "java.se,jdk.unsupported,jdk.zipfs,jdk.crypto.ec,jdk.charsets"
RUN = """#!/bin/sh
set -eu
p=$0
# Resolve our installed symlink on both Linux and macOS (no readlink -f).
while [ -L "$p" ]; do
  link=$(readlink "$p")
  case "$link" in /*) p=$link ;; *) p=$(dirname "$p")/$link ;; esac
done
home=$(CDPATH= cd -P "$(dirname "$p")/.." && pwd)
exec "$home/runtime/bin/java" -jar "$home/app/origin-sieve.jar" "$@"
"""


def run(args):
    subprocess.run([str(x) for x in args], check=True)


def archive(src, out, prefix=""):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for f in sorted(src.rglob("*")):
            if f.is_file():
                z.write(f, prefix + f.relative_to(src).as_posix())


def notices(directory):
    original = ROOT / "target" / "runtime-deps"
    jars = sorted(original.glob("*.jar"))
    if not jars or not any(j.name.startswith("spring-boot-") for j in jars):
        raise SystemExit("Missing Maven runtime JARs: run the copy-dependencies command in scripts/README.md")
    directory.mkdir(parents=True)
    shutil.copyfile(ROOT / "LICENSE", directory / "OriginSieve-LICENSE.txt")
    shutil.copyfile(ROOT / "scripts/licenses/Apache-2.0.txt", directory / "Apache-2.0.txt")
    lines = ["Runtime dependencies of this OriginSieve JAR", "", "Filename | SHA-256 of original JAR | upstream notices"]
    for jar in jars:
        found = []
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                base = name.split("/")[-1]
                if not re.match(r"^(license|notice|copyright|dependencies)([.\-_]|$)", base, re.I):
                    continue
                path = Path(name)
                if path.is_absolute() or ".." in path.parts or "\\" in name:
                    raise ValueError("Unexpected notice path")
                dest = directory / jar.stem / path
                dest.parent.mkdir(parents=True, exist_ok=True)
                dest.write_bytes(z.read(name))
                found.append(base)
        if not any(re.match("license", n, re.I) for n in found):
            if jar.name not in APACHE:
                raise SystemExit(f"Review license for new runtime dependency {jar.name}")
            found.append("Apache-2.0.txt / " + APACHE[jar.name])
        lines.append(f"{jar.name} | {sha256(jar)} | {', '.join(found)}")
    (directory / "DEPENDENCIES.txt").write_text("\n".join(lines)+"\n", encoding="utf-8")


def app_inputs(tmp):
    app = tmp / "app"
    app.mkdir()
    notices(app / "licenses")
    jar = app / "origin-sieve.jar"
    shutil.copyfile(ROOT / "target/origin-sieve.jar", jar)
    # Shade normally collapses duplicate META-INF/LICENSE and NOTICE entries.
    # Add each original attribution under its own unique path in the distributed JAR.
    with zipfile.ZipFile(jar, "a", compression=zipfile.ZIP_DEFLATED) as z:
        for f in sorted((app / "licenses").rglob("*")):
            if f.is_file():
                z.write(f, "META-INF/origin-sieve/" + f.relative_to(app / "licenses").as_posix())
    return app


def build(out, common=False):
    key = target()
    if key not in EXT:
        raise SystemExit(f"Unsupported native target {key}")
    jdk = Path(os.environ["JAVA_HOME"])
    release = (jdk / "release").read_text()
    if f'IMPLEMENTOR_VERSION="Temurin-{JDK_VERSION}"' not in release:
        raise SystemExit(f"Set JAVA_HOME to Eclipse Temurin {JDK_VERSION} (scripts/runtime.py)")
    suffix = ".exe" if os.name == "nt" else ""
    out = out.resolve()
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="originsieve-") as work:
        tmp = Path(work)
        app = app_inputs(tmp)
        if common:
            shutil.copyfile(app / "origin-sieve.jar", out / (PREFIX + ".jar"))
            archive(app / "licenses", out / (PREFIX + "-notices.zip"), "licenses/")
            archive(ROOT / "examples", out / (PREFIX + "-examples.zip"), "examples/")
        source_name = LOCK["sources"][0]
        (app / "RUNTIME-SOURCE.txt").write_text(
            f"Eclipse Temurin {JDK_VERSION}, GPLv2 with the Classpath Exception.\n"
            "See runtime/legal for per-module terms and TEMURIN-NOTICE.\n"
            "Corresponding source is distributed alongside the installer as:\n" + source_name +
            "\nUpstream: " + BASE + source_name + "\nUpstream build scripts: https://github.com/adoptium/temurin-build\n",
            encoding="utf-8")
        shutil.copyfile(jdk / "NOTICE", app / "TEMURIN-NOTICE")
        shutil.copyfile(jdk / "release", app / "TEMURIN-BUILD.txt")
        runtime = tmp / "runtime"
        run([jdk / "bin" / ("jlink"+suffix), "--add-modules", MODULES, "--no-header-files",
             "--no-man-pages", "--strip-debug", "--compress", "zip-6", "--output", runtime])
        if not (runtime / "legal/java.base/LICENSE").is_file():
            raise SystemExit("Missing runtime licensing data")
        package = out / f"{PREFIX}-{key}.{EXT[key]}"
        if key.startswith("windows"):
            msi = tmp / "installer"
            run([jdk / "bin/jpackage.exe", "--type", "msi", "--name", "origin-sieve", "--input", app,
                 "--main-jar", "origin-sieve.jar", "--runtime-image", runtime, "--dest", msi,
                 "--app-version", VER, "--vendor", "OriginSieve contributors", "--description",
                 "Compare Spring Boot config origins offline", "--win-console", "--win-per-user-install",
                 "--install-dir", "OriginSieve", "--win-upgrade-uuid", "DC1EF024-50F8-4D27-9210-C7EA53A76D2B"])
            built, = msi.glob("*.msi")
            shutil.copyfile(built, package)
        else:
            stage = tmp / "root"
            prefix = stage / ("usr/local" if key.startswith("macos") else "usr")
            home = prefix / "lib/origin-sieve"
            (home / "bin").mkdir(parents=True)
            shutil.move(app, home / "app")
            shutil.move(runtime, home / "runtime")
            launch = home / "bin/origin-sieve"
            launch.write_text(RUN, encoding="ascii")
            launch.chmod(0o755)
            (prefix / "bin").mkdir()
            (prefix / "bin/origin-sieve").symlink_to("../lib/origin-sieve/bin/origin-sieve")
            if key.startswith("macos"):
                run(["pkgbuild", "--root", stage, "--install-location", "/", "--ownership", "recommended",
                     "--identifier", "io.github.sssjack.origin-sieve", "--version", VER, package])
            else:
                control = stage / "DEBIAN"
                control.mkdir()
                (control / "control").write_text(f"""Package: origin-sieve
Version: {VER}
Section: devel
Priority: optional
Architecture: amd64
Maintainer: OriginSieve contributors <sssjack@users.noreply.github.com>
Depends: libc6 (>= 2.27), libgcc-s1, libstdc++6, zlib1g
Homepage: https://github.com/sssjack/origin-sieve
Description: Offline Spring Boot configuration-origin preflight CLI
 Includes an Eclipse Temurin runtime. No separately installed Java required.
""", encoding="utf-8")
                run(["dpkg-deb", "-Zgzip", "-z6", "--build", "--root-owner-group", stage, package])
        print("Built:", package)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--out", type=Path, default=ROOT / "dist")
    cli.add_argument("--common", action="store_true", help="also emit standalone JAR, examples and notices")
    args = cli.parse_args()
    build(args.out, args.common)
