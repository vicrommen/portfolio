# ADR-0095: One job per test suite

## Status

Accepted

## Context

Each Java project has its own test suites ([ADR-0022](../../../testing/0022-separate-test-suites.md)), its own Gradle wrapper and no build at the repository root: the projects are independent and may use different stacks. A single job that runs `./gradlew check` hides which suite failed behind one red mark and runs the suites one after another.

## Decision

- The pipeline has one job per project and test suite, named `<project>-<suite>-test`:

| Suite        | Gradle task        | Job suffix          |
|--------------|--------------------|---------------------|
| Unit         | `test`             | `-unit-test`        |
| Integration  | `integrationTest`  | `-integration-test` |
| End-to-end   | `endToEndTest`     | `-e2e-test`         |
| Architecture | `architectureTest` | `-arch-test`        |

- A project gets a job only for the suites it has: the shared kernel has no end-to-end job.
- Each job runs from the folder of its project (`defaults.run.working-directory`) with the project's own wrapper (`./gradlew <task>`). There is no Gradle wrapper or build at the repository root.
- A new Java project adds its jobs to the pipeline in the same change that creates it.

## Consequences

- The failing project and suite are visible in the list of jobs, without opening the logs.
- The suites run in parallel, on separate runners.
- Each job checks out the code, installs its tools and compiles the project again, which costs runner time and repeats the same steps in the workflow.
- The Gradle version used in the pipeline is the one each project declares in its wrapper, the same as on a developer machine.

## Examples

### Good: A job for one suite of one project

```yaml
order-service-integration-test:
  runs-on: ubuntu-latest
  defaults:
    run:
      working-directory: order-service
  steps:
    # ...
    - name: Execute tests
      run: ./gradlew integrationTest
```

### Bad: Every suite in one job

```yaml
order-service-test:
  steps:
    - run: ./gradlew check   # a red mark does not tell which suite failed
```

### Bad: A wrapper at the repository root

```yaml
- run: ./gradlew :order-service:test   # requires a root build that couples the independent projects
```

## Real world examples

- [.github/workflows/PR-testing.yml](../../../../../.github/workflows/PR-testing.yml): the jobs of `order-service` and of the shared kernel.

## Related ADRs

- [ADR-0022: Separate test suites](../../../testing/0022-separate-test-suites.md)
- [ADR-0094: Pipeline triggers](0094-pipeline-triggers.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
- [ADR-0104: Test report artifacts](0104-test-report-artifacts.md)
