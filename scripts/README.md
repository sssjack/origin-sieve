# Packaging and release engineering

The native installers include a locked Eclipse Temurin 21 HotSpot runtime; no separate Java install or network connection is needed **to run** OriginSieve. The separate all-platform JAR requires Java 17+. Host builds need Maven 3.9+, Python 3.10+ and the exact native JDK in [runtime.py](runtime.py). Build on the target operating system: JDK images/launchers are not cross-compiled.

| Asset suffix | Package | Installed command |
|---|---|---|
| linux-x64.deb | Debian/Ubuntu GNU/Linux amd64 | `/usr/bin/origin-sieve` |
| windows-x64.msi | Windows x64, current user | `%LOCALAPPDATA%\OriginSieve\origin-sieve.exe`; not added to global PATH |
| macos-arm64.pkg | macOS, Apple Silicon | `/usr/local/bin/origin-sieve` |
| macos-x64.pkg | macOS, Intel | `/usr/local/bin/origin-sieve` |
| .jar | Standalone JVM application | `java -jar origin-sieve-0.1.0.jar --version` |

Each release prefix is `origin-sieve-<version>`. Windows and macOS artifacts do not carry a publisher signature; macOS packages are not notarized. Managed devices may disallow installation. Use the JAR with an approved Java runtime instead of bypassing device security. The Linux package is a .deb installer, not an AppImage. There is no system service or GUI.

## Build and test locally

1. From the repository root, `python scripts/runtime.py jdk /path/to/temporary/toolchains` downloads and validates the official JDK in the lock. Export the printed `JAVA_HOME` and prepend its `bin` to PATH (PowerShell: `$env:JAVA_HOME = '...'; $env:Path = "$env:JAVA_HOME\bin;$env:Path"`). The helper sets both automatically inside GitHub Actions. Use an empty directory you control.
2. `mvn -B -ntp clean verify org.apache.maven.plugins:maven-dependency-plugin:3.9.0:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/runtime-deps`. In PowerShell quote each `-D...` option. Build dependencies are fetched from Maven Central.
3. `python scripts/smoke.py --jar target/origin-sieve.jar` and `python qa/verify_cli.py target/origin-sieve.jar` exercise CLI behavior and the independent SpringApplication reference.
4. `python scripts/package.py --common` writes the **current host's** native installer, standalone JAR, examples ZIP and license archive to `dist/`. Linux needs dpkg-deb; Windows needs WiX 3.x candle/light on PATH; macOS needs pkgbuild (Xcode command-line tools). No signing credentials are needed or used.
5. Install the actual artifact and run `python scripts/smoke.py --installed /path/to/origin-sieve --examples-zip dist/origin-sieve-0.1.0-examples.zip`. Smoke checks all three exit codes (0/1/2), the exact source change and missing-file diagnostic, from an unrelated working directory with space-containing manifest paths. It sets a nonexistent JAVA_HOME and intercepts PATH lookups of java when testing native launchers. To test Linux without installing system-wide, use `dpkg-deb -x dist/*.deb staging`, then select `staging/usr/bin/origin-sieve`.

## What is bundled

- The application is MIT-licensed. All resolved application runtime dependencies are recorded with their original hashes in the notices ZIP and under `META-INF/origin-sieve/` of the release JAR. Original license/notice files are retained by component. A new dependency without a bundled license requires an explicit license review before packaging.
- Eclipse Temurin is distributed under GPLv2 with the Classpath Exception and module-specific additional terms. The native package retains the generated runtime's `legal/` tree, upstream NOTICE, release metadata and a pointer to corresponding sources. Every public release separately includes the **actual source tarball matching the JDK** and checksums its bytes. The OpenJDK source archive is large and is not needed to run the CLI. See [Adoptium licensing](https://adoptium.net/docs/faq/) and [upstream release](https://github.com/adoptium/temurin21-binaries/releases/tag/jdk-21.0.13.1%2B2).
- JDK binaries/source are pinned per OS, architecture and SHA-256 in runtime.py. To update, review the official Adoptium release and hashes for all four binaries and corresponding source together, then rerun every native test.

## CI and publication

- `Build and test` runs on changes to main, pull requests or manual dispatch. It uses native Ubuntu 22.04 x64, Windows Server 2022 x64 with WiX 3, macOS 15 Apple Silicon and macOS 15 Intel runners. All build and test the JAR, create their real installer, install it, launch the installed binary, and run the success, drift and missing examples. Linux also runs the independent SpringApplication oracle and the distribution JAR against the examples ZIP. Per-OS Actions artifacts expire after 7 days.
- `Release` is **manual**. Select the repository's default branch, enter the exact plain Maven version (e.g. `0.1.0`, not `v0.1.0`). It refuses to overwrite an existing tag and rebuilds the same commit through the entire CI matrix; it does **not** trust yesterday's successful run. Matching OpenJDK source is included; a strict allowlist checks that every expected asset exists with no extras. SHA256SUMS covers every payload except itself.
- Only after all builds/installs pass does it create a draft targeting the selected commit. The workflow downloads every asset **from the draft**, compares filenames and exact checksum manifest, verifies each hash, then publishes. A final readback downloads the public files without credentials. Drafts are not publicly downloadable; if the draft readback fails, do not announce it. If the final post-publication network check fails, the release may already be public: inspect the public result before retrying. The workflow does not overwrite or delete releases.
- Checksums help detect corruption; they are not independent publisher signatures. Linux: `sha256sum --check --ignore-missing SHA256SUMS`; macOS: `shasum -a 256 path/to/file`; PowerShell: `Get-FileHash path/to/file -Algorithm SHA256`. Compare the exact filename and digest.
- Enable **Settings → Pages → Source: GitHub Actions**. The Pages workflow publishes only `site/`, not fixtures, build outputs or the repository root. For a local preview, run `python -m http.server 8080 --directory site` and open http://localhost:8080/.

Links: [runner images](https://github.com/actions/runner-images), [JDK packaging requirements](https://docs.oracle.com/en/java/javase/21/jpackage/packaging-overview.html), [GitHub Pages deployment](https://docs.github.com/en/pages/getting-started-with-github-pages/using-custom-workflows-with-github-pages).
