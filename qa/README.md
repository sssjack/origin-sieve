# Independent CLI acceptance checks

After building the shaded JAR, run from the repository root:

    python3 qa/verify_cli.py target/origin-sieve.jar

Use Python 3.8+ and put a JDK (both `java` and `javac`) on PATH. CI uses JDK 21. This suite starts the packaged CLI in separate JVMs. A subset also compiles and runs a minimal, real `SpringApplication` with the exact Spring Boot classes shipped in the JAR. It compares winners, shadow order, document and line metadata, and value-change flags against that independent launch path. All application inputs and values are synthetic; no service, credentials, running application or network access is used.

It checks a **bounded** local configuration contract, not parity with custom applications, alternate Boot versions, third-party loaders, typed binding, or arbitrary JVM startup flags. Differences from a complete application are expected outside this support boundary. Source identity is relative file and document (not line number) or the manifest's env/cli source category. Repeated entries in one Java properties document are not separate property sources. A changed shadow chain is visible in the evidence; it is not itself a changed winner.

A symlink test is skipped if the host does not allow creating synthetic symlinks. The fixture directory and temporary oracle classes are cleaned up when the suite ends.
