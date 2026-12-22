# ADR-0096: Job toolchain setup

## Status

Accepted

## Context

A GitHub-hosted runner starts empty: every job must install the JDK that runs Gradle and the projects ([ADR-0006](../../../platform/0006-java-25.md)). Downloading the Gradle distribution and every dependency on each job is slow, and a `gradle-wrapper.jar` changed in a pull request would run arbitrary code in the pipeline.

## Decision

Every job that runs Gradle has these steps, in this order:

1. `actions/checkout`: gets the code.
2. `actions/setup-java` with `distribution: temurin` and the Java version of [ADR-0006](../../../platform/0006-java-25.md).
3. `gradle/actions/setup-gradle`: caches the Gradle distribution and the dependencies between runs, and validates that `gradle-wrapper.jar` is an official one.
4. `./gradlew <task>`.

The jobs that run a test suite then upload its reports ([ADR-0104](0104-test-report-artifacts.md)).

- The Gradle version is not set in the workflow: it is the one in the project's `gradle/wrapper/gradle-wrapper.properties`.
- The actions are referenced by major version (for example, `actions/setup-java@v5`).

## Consequences

- The pipeline builds with the same Java and Gradle versions as a developer machine.
- Runs after the first one reuse the cache and start faster.
- A pull request that replaces `gradle-wrapper.jar` with an unofficial one fails before any Gradle code runs.
- Changing the Java version means updating ADR-0006, the projects and every job of the workflow.

## Examples

### Good: The setup steps of a job

```yaml
steps:
  - name: Get code
    uses: actions/checkout@v7
  - name: Install java
    uses: actions/setup-java@v5
    with:
      distribution: temurin
      java-version: '25'
  - name: Install gradle
    uses: gradle/actions/setup-gradle@v5
  - name: Execute tests
    run: ./gradlew test
```

### Bad: The Gradle version set in the workflow

```yaml
- uses: gradle/actions/setup-gradle@v5
  with:
    gradle-version: '9.0'   # may differ from the wrapper used on developer machines
- run: gradle test
```

### Bad: Running Gradle without setup-gradle

```yaml
- uses: actions/setup-java@v5
  with:
    distribution: temurin
    java-version: '25'
- run: ./gradlew test   # no cache, and the wrapper jar is not validated
```

## Real world examples

- [.github/workflows/PR-testing.yml](../../../../../.github/workflows/PR-testing.yml)

## Related ADRs

- [ADR-0005: Use LTS runtime versions](../../../platform/0005-use-lts-runtime-versions.md)
- [ADR-0006: Java 25 for Java microservices](../../../platform/0006-java-25.md)
- [ADR-0094: Pipeline triggers](0094-pipeline-triggers.md)
- [ADR-0095: One job per test suite](0095-one-job-per-test-suite.md)
- [ADR-0104: Test report artifacts](0104-test-report-artifacts.md)
