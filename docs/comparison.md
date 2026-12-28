# When to use OriginSieve

Two manifests can resolve a property to the same text while disagreeing about who controls it. If yesterday’s winner was a checked-in prod file and today's winner is a deployment variable, removing that variable later will change behavior. A value-only diff misses the handoff. OriginSieve is meant for a code review or CI job **before** either launch, using only its supported local inputs.

| Your question | What to use | Why |
|---|---|---|
| What does the application actually see, including sources loaded by my application code? | [Spring Boot Actuator: Environment](https://docs.spring.io/spring-boot/api/rest/actuator/env.html) | Inspect the running application's environment, source order and available origin metadata via an authorized endpoint. Use this when the real process is the source of truth. |
| Where do I edit this setting across several profiles? | [Spring Profile Editor](https://github.com/cinari4/spring-profile-editor-docs) | Its IDE grid puts values for different profiles side by side and lets you jump back to the source file. |
| What did Spring Cloud Config Server return for these labels and profiles? | [Intuit Spring Cloud Config Inspector](https://github.com/intuit/intuit-spring-cloud-config-inspector) | Its resolution tree and cross-label/profile diff address Config Server responses. It already supports both provenance inspection and comparison. |
| Will a proposed local launch still resolve a watched key from the source I expect, even if the value looks the same? | OriginSieve | Compare two explicit scenarios without launching the business application. A source assertion can fail a CI step, and the report doesn't need the property value. |

This compares the workflows that the projects document. We have not established that no plugin, shell script, third-party CI integration or private tool can do the same thing. An application-level integration test is a better choice when custom code or remote configuration decides the result.

## Why require files explicitly?

[Spring Boot issue #53249](https://github.com/spring-projects/spring-boot/issues/53249) gives a concrete example. The reporter observed that, in an explicit semicolon-separated location group, a missing required file could be ignored when the first member was optional. Reordering members reportedly changed the result. Another participant reported a three-member reproduction. As of **2026-12-28** the issue was open and marked `status: waiting-for-triage`; these are reports, not an accepted specification or an upstream fix.

OriginSieve does not parse grouped Spring location strings and does not claim to fix Spring Boot. Its own manifest lists files individually. If you declare a file as required, its absence is a failed preflight independently of how a particular Boot release would handle a location group. See Spring's [external configuration reference](https://docs.spring.io/spring-boot/reference/features/external-config.html) for the actual application’s broader precedence and location rules.
