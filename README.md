# OriginSieve

**Catch a Spring Boot configuration override even when the value hasn't changed.**

[English](README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) | [Interactive demo](https://sssjack.github.io/origin-sieve/) · [Download v0.1.0](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0) · [Tool comparison](docs/comparison.md) · [MIT license](LICENSE)

Yesterday, `demo.mode` came from `application-prod.properties`. Today a deployment variable supplies the same value. Nothing looks different, but editing the file will no longer change production. OriginSieve compares two local launch descriptions, identifies the winning source and shows what it overrode. You can make “this key must come from this file” a CI check.

![OriginSieve's report explorer showing a configuration comparison](https://sssjack.github.io/origin-sieve/preview.png)

[Open the original screenshot on the website](https://sssjack.github.io/origin-sieve/preview.png)

## Try the failing example

From the source tree with **JDK 21 and Maven 3.9**:

```sh
mvn clean verify
java -jar target/origin-sieve.jar compare examples/before.json examples/after.json
java -jar target/origin-sieve.jar compare examples/before.json examples/drift.json
```

The last command is meant to fail. Look for `demo.mode`: the text is unchanged, but an environment override has taken control and the candidate requires a file to win. Unlike a plain diff, the exit code tells your deployment job to stop. The compared values aren't printed. In the shipped example, the row says `SOURCE_CHANGED`, `valueChanged: false`, `file:application-prod.properties` (line 2) → `env`. To exercise a missing required file, replace `drift.json` with `missing.json`; expect `UNKNOWN` and `MISSING_REQUIRED_FILE`, not a successful empty report.

**Install without building.** In the [releases](https://github.com/sssjack/origin-sieve/releases/tag/v0.1.0), choose the [standalone JAR](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0.jar) (supply Java yourself) or an installer with its own Java runtime: Linux x64 `.deb`, Windows x64 `.msi`, macOS arm64/x64 `.pkg`. The examples are separate: extract the [examples ZIP](https://github.com/sssjack/origin-sieve/releases/download/v0.1.0/origin-sieve-0.1.0-examples.zip) in your current working directory so the manifest is at `examples/before.json`. Compare your download's SHA-256 against `SHA256SUMS`; e.g. `shasum -a 256 <filename>` on macOS, `Get-FileHash <filename> -Algorithm SHA256` in PowerShell. The installers are unsigned, and the macOS packages are not notarized. If your organization requires signed software, use an approved build path rather than weakening device security.

For an installed Linux/macOS command, substitute `origin-sieve` for `java -jar target/origin-sieve.jar`. In Windows PowerShell use `& "$env:LOCALAPPDATA\OriginSieve\origin-sieve.exe" compare examples/before.json examples/after.json`. For the separately downloaded JAR, change `target/origin-sieve.jar` to its actual filename.

## Describe a launch

Place this manifest beside the config files it references; paths resolve from the manifest, not your shell. For a complete pair, copy the checked-in [examples](examples/).

```json
{
  "files": ["application.properties"],
  "profiles": ["prod"],
  "env": {},
  "cli": {},
  "watch": ["demo.mode"],
  "expect": {"demo.mode": "file:application-prod.properties"}
}
```

- **`files`**: ordered, explicit local `.properties`, `.yaml` or `.yml` files. Listed files are required unless prefixed with `optional:`; a generated profile variant is not itself required. List a critical variant explicitly if it must exist.
- **`profiles`**, **`env`**, **`cli`**: declare the active profiles, simulated environment variables and simulated CLI properties. Ordinary settings such as `DEMO_MODE` or `demo.mode` are allowed. Host environment variables and JVM system properties are not launch inputs.
- **`watch`**: nonempty list of canonical scalar keys; use the same list in both manifests. **`expect`**: optional assertions for the **after** scenario only. The source is `file:<relative-path>`, `env` or `cli`. A difference without a failed assertion is informative, not a failed gate.

## Read the result and use it in CI

| Exit | Meaning | Next step |
|---:|---|---|
| 0 | Comparison completed; candidate source assertions passed (or none were supplied). | Review any changes you care about. |
| 1 | Comparison completed; a candidate source assertion failed. | Inspect the winning and shadowed sources; change the launch or the assertion deliberately. |
| 2 | No reliable comparison: e.g. invalid manifest, unsupported input or a missing required file. | Fix the inputs; do not interpret this as “unchanged”. |

Run the comparison as a **standalone CI step**; preserve its exit code instead of piping it through a formatter. To write the JSON locally, append `> report.json` to the command. Preview the report explorer with `python3 -m http.server 8000 --bind 127.0.0.1 --directory site`, open [localhost:8000](http://127.0.0.1:8000/), and select your report. The static viewer reads the file in the browser; it is not a Java engine running in JavaScript. To deploy the viewer, serve **only `site/`** with a static host. Do not serve the project root, scenarios or generated reports.


### Reproduce the checks

For v0.1.0, a clean Linux/JDK 21 build passed 26 Maven tests (23 engine/input checks and 3 reference launches). `mvn test` includes three fresh-JVM reference runs of a minimal Spring application: three watched keys per scenario, comparing effective values and source chains. For a separate, black-box check of the packaged artifact, run `python3 qa/verify_cli.py target/origin-sieve.jar` with JDK 21 and Python 3.8+ on PATH. [Packaging and release instructions](scripts/README.md) · [Acceptance suite and test boundaries](qa/README.md) · [Native build and installation workflow](.github/workflows/build.yml).

### GitHub Actions example

These are steps for a checkout of this project. Replace the two example paths with your own test manifests; leave the exit code intact. To run unit tests alone, use `mvn test`. `mvn clean verify` also packages the JAR. The first build needs network access to fetch dependencies; the comparison itself does not.

```yaml
# .github/workflows/preflight.yml (steps, after checkout and Java setup)
- name: Build and test OriginSieve
  run: mvn --batch-mode clean verify
- name: Check candidate configuration
  run: java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json
```

On Windows PowerShell 5.1, save the report using redirection in `cmd.exe` instead: `cmd /d /c "java -jar target/origin-sieve.jar compare examples/before.json examples/after.json > report.json"`. This avoids a UTF-16 report in a viewer expecting UTF-8.

For a fork, choose **Settings → Pages → Build and deployment → Source: GitHub Actions**. The [Pages workflow](.github/workflows/pages.yml) publishes the static viewer, not the CLI.

## What is (and isn't) evaluated

- Uses Spring Boot **4.2.1** ConfigData for the supported local inputs, including profile-specific files and simple relative file imports. It does **not** start your app, instantiate beans, or load its extensions. A result models these inputs under this pinned engine, not necessarily your production Boot version.
- Use placeholders/SpEL, custom config loaders, remote imports, Config Server, grouped locations, or profile groups? They are outside the supported model. The tool is not a full Spring launch simulator or a typed `@ConfigurationProperties` binder. Run an application-level test or consult Actuator for runtime-only behavior.
- A source identity is the relative filename plus document index, or the category `env` / `cli`. Moving text to a new line in the same document does not count as a source change. Changing one environment-variable alias to another within `env` is not distinguishable. Relative paths are compared literally: two different checkout roots can both have the same logical source, `file:application.properties`.
- Reports omit property values, value hashes and absolute file paths. Key names, relative filenames, line numbers, which source won and whether values differ can still be sensitive. Use synthetic inputs in public examples; keep real reports and manifests private. Config snapshots are staged temporarily on the local machine.

## Choose the right tool

Check a **running application** with [Actuator](https://docs.spring.io/spring-boot/api/rest/actuator/env.html). Edit profile files side by side with [Spring Profile Editor](https://github.com/cinari4/spring-profile-editor-docs). Compare Config Server responses for two labels or profiles with [Intuit Config Inspector](https://github.com/intuit/intuit-spring-cloud-config-inspector). Use OriginSieve when your inputs are local and you want CI to check **which source will win**, without running the application.

The [comparison with Actuator, Spring Profile Editor and Intuit Config Inspector](docs/comparison.md) explains when to use each tool and why [Spring Boot #53249](https://github.com/spring-projects/spring-boot/issues/53249) is relevant. OriginSieve is independent; it does not patch or speak for Spring Boot.
