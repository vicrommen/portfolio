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
| Contract     | `contractTest`     | `-contract-test`    |
| Integration  | `integrationTest`  | `-integration-test` |
| End-to-end   | `endToEndTest`     | `-e2e-test`         |
| Architecture | `architectureTest` | `-arch-test`        |

- The jobs come from a matrix whose `include` lists every combination of project and suite, with `fail-fast: false`: by default, the first job that fails cancels the others.
- The contracts are checked before any other job: a job per consumer, `<project>-contracts-check`, runs `checkContracts`, which includes its contract tests, and the jobs of the matrix need it ([ADR-0120](../../../testing/0120-versioned-contracts.md)). A consumer has no `-contract-test` job.
- A project gets a job only for the suites it has: the shared kernel has no end-to-end job, and only the services that produce messages for others have a `-contract-test` job.
- Each job runs from the folder of its project (`defaults.run.working-directory`) with the project's own wrapper (`./gradlew <task>`). There is no Gradle wrapper or build at the repository root.
- A new Java project adds its combinations to the matrix in the same change that creates it.

## Consequences

- The failing project and suite are visible in the list of jobs, without opening the logs.
- The suites run in parallel, on separate runners, once the contracts are checked: every run takes longer by that job.
- An outdated contract stops the pipeline before the other suites, so their failures are not seen until it is updated.
- Each job checks out the code, installs its tools and compiles the project again, which costs runner time.
- The Gradle version used in the pipeline is the one each project declares in its wrapper, the same as on a developer machine.

## Examples

### Good: One job for each combination of project and suite

```yaml
test:
  name: ${{ matrix.project }}-${{ matrix.suite }}-test
  strategy:
    fail-fast: false
    matrix:
      include:
        - { project: order-service, suite: integration, gradle-task: integrationTest }
        # ...
  uses: ./.github/workflows/ms-testing.yml   # runs ./gradlew <gradle-task> from the working directory
  with:
    working-directory: ${{ matrix.project }}
    gradle-task: ${{ matrix.gradle-task }}
```

### Bad: A matrix that crosses every project with every suite

```yaml
matrix:
  project: [shared-kernel, order-service]
  gradle-task: [test, endToEndTest]   # the shared kernel has no end-to-end suite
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

- [.github/workflows/PR-testing.yml](../../../../../.github/workflows/PR-testing.yml): the jobs of the microservices and of the shared kernel.

## Related ADRs

- [ADR-0022: Separate test suites](../../../testing/0022-separate-test-suites.md)
- [ADR-0094: Pipeline triggers](0094-pipeline-triggers.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
- [ADR-0120: Versioned contracts](../../../testing/0120-versioned-contracts.md)
