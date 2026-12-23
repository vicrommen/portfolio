# ADR-0106: Reusable test workflow

## Status

Accepted

## Context

There is one job per project and test suite ([ADR-0095](0095-one-job-per-test-suite.md)), and all of them have the same steps: only the folder of the project and the Gradle task change. Copied in every job, a change in one step must be repeated in all of them, and a job that is missed behaves differently without any warning.

## Decision

- The steps that run a test suite are defined only in `.github/workflows/ms-testing.yml`, a reusable workflow (`on: workflow_call`).
- It receives what changes between suites as required inputs:
  - `working-directory`: the folder of the project, from the repository root.
  - `gradle-task`: the Gradle task that runs the suite.
- The pipeline calls it with `uses: ./.github/workflows/ms-testing.yml` and defines no steps of its own to run a suite.
- Inside it, names that must be unique in a run are built from the inputs, never from `github.job`, which has the same value in every call.

## Consequences

- A step is changed in one place and applies to every project and suite.
- Every suite runs in the same way, including those of a new project.
- GitHub shows each check with the name of the calling job followed by the one of the reusable workflow, such as `order-service-unit-test / test`. The required checks of a branch must use that name.
- A project that needs different steps, such as one that is not built with Gradle, cannot use this workflow as it is.

## Examples

### Good: A job that calls the reusable workflow

```yaml
uses: ./.github/workflows/ms-testing.yml
with:
  working-directory: order-service
  gradle-task: integrationTest
```

### Bad: The steps copied in a job

```yaml
order-service-integration-test:
  runs-on: ubuntu-latest
  steps:   # the same steps as the other suites, to be changed one by one
    - uses: actions/checkout@v7
    # ...
    - run: ./gradlew integrationTest
```

### Bad: A unique name built from the job

```yaml
name: ${{ github.job }}-reports   # test-reports in every call
```

## Real world examples

- [.github/workflows/ms-testing.yml](../../../../../.github/workflows/ms-testing.yml): the reusable workflow.
- [.github/workflows/PR-testing.yml](../../../../../.github/workflows/PR-testing.yml): the pipeline that calls it.

## Related ADRs

- [ADR-0095: One job per test suite](0095-one-job-per-test-suite.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
- [ADR-0104: Test report artifacts](0104-test-report-artifacts.md)
- [ADR-0105: Test result summaries](0105-test-result-summaries.md)
