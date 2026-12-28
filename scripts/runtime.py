"""Locked Eclipse Temurin JDK/toolchain and corresponding-source download. No credentials."""
from pathlib import Path
import argparse
import hashlib
import json
import os
import platform
import subprocess
import tarfile
import zipfile

VERSION = "21.0.13.1+2"
BASE = "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/"
LOCK = {
    "linux-x64": ("OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz", "bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e"),
    "windows-x64": ("OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip", "bbebea1469996b276683c9299c227b294f85c847039c82633218186a4ad4fbf2"),
    "macos-arm64": ("OpenJDK21U-jdk_aarch64_mac_hotspot_21.0.13.1_2.tar.gz", "48067f2b7c958ed104a9d8a5749be7d25220b0a356b4d2d1bcfaab3e16ad0b14"),
    "macos-x64": ("OpenJDK21U-jdk_x64_mac_hotspot_21.0.13.1_2.tar.gz", "1b5eff1741bb83d32e2e19aade71452bb42e40f047c01d3e178d438304c9a26d"),
    "sources": ("OpenJDK21U-jdk-sources_21.0.13.1_2.tar.gz", "427e3eaec042f61c93258b5a42c86f3ddbad45a2ba95132dd4a3e3c07414bc8c"),
}


def target():
    os_name = {"Darwin": "macos", "Linux": "linux", "Windows": "windows"}[platform.system()]
    arch = {"aarch64": "arm64", "arm64": "arm64", "x86_64": "x64", "amd64": "x64"}[platform.machine().lower()]
    return f"{os_name}-{arch}"


def sha256(path):
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def fetch(key, dest):
    name, digest = LOCK[key]
    dest.mkdir(parents=True, exist_ok=True)
    path = dest / name
    if not path.is_file() or sha256(path) != digest:
        tmp = dest / (name + ".part")
        subprocess.run(["curl", "-fsSL", "--retry", "3", "--proto", "=https", "-o", str(tmp), BASE + name], check=True)
        if sha256(tmp) != digest:
            raise SystemExit(f"Checksum mismatch: {name}")
        tmp.replace(path)
    return path


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("kind", choices=["jdk", "sources"])
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    dest = args.destination.resolve()
    file = fetch("sources" if args.kind == "sources" else target(), dest)
    if args.kind == "sources":
        print(file)
    else:
        if file.suffix == ".zip":
            with zipfile.ZipFile(file) as z:
                z.extractall(dest)
        else:
            # The archive's SHA-256 is checked against this repository's lock above.
            subprocess.run(["tar", "-xf", str(file), "-C", str(dest)], check=True)
        home = dest / ("jdk-" + VERSION)
        if platform.system() == "Darwin":
            home = home / "Contents" / "Home"
        if not (home / "release").is_file():
            raise SystemExit(f"Missing JDK release metadata: {home}")
        print(f"JAVA_HOME={home}")
        if os.getenv("GITHUB_ENV"):
            with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as f:
                print(f"JAVA_HOME={home}", file=f)
            with open(os.environ["GITHUB_PATH"], "a", encoding="utf-8") as f:
                print(home / "bin", file=f)
