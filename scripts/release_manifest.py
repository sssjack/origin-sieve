"""Strictly enumerate and checksum all expected release payloads; reject partial or extra files."""
import argparse
from pathlib import Path
import sys
from package import EXT, PREFIX
from runtime import LOCK, sha256


def expected():
    return sorted([f"{PREFIX}-{k}.{v}" for k, v in EXT.items()] +
                  [PREFIX + ext for ext in [".jar", "-notices.zip", "-examples.zip"]] +
                  [LOCK["sources"][0]])


def verify(directory, write=False):
    actual = sorted(p.name for p in directory.iterdir() if p.name != "SHA256SUMS")
    if set(actual) != set(expected()):
        raise ValueError(f"Release payload mismatch. Missing: {set(expected()) - set(actual)}; extra: {set(actual) - set(expected())}")
    hashes = []
    for f in actual:
        path = directory / f
        if path.is_symlink() or not path.is_file() or path.stat().st_size < 1:
            raise ValueError(f"Not a regular nonempty asset: {f}")
        hashes.append(sha256(path))
    source, digest = LOCK["sources"]
    if hashes[actual.index(source)] != digest:
        raise ValueError("The corresponding OpenJDK source does not match the pinned runtime.")
    manifest = "".join(f"{s}  {f}\n" for s, f in zip(hashes, actual))
    file = directory / "SHA256SUMS"
    if write:
        file.write_bytes(manifest.encode("ascii"))
    elif file.read_bytes() != manifest.encode("ascii"):
        raise ValueError("SHA256SUMS differs from verified payloads")
    print(f"Verified all {len(actual)} payloads against the release contract.")


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("directory", type=Path)
    p.add_argument("--write", action="store_true")
    a = p.parse_args()
    verify(a.directory, a.write)
