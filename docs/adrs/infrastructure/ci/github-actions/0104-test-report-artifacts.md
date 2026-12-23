# ADR-0104: Test report artifacts

## Status

Accepted

## Context

The runner of a job is destroyed when the job ends, and the reports that Gradle writes in `build/reports` are lost with it. Only the log is left, which makes a failure hard to investigate, above all in the integration and end-to-end suites, which are the slowest to reproduce locally.

Gradle writes two kinds of report there: the HTML report of the tests (`tests/<task>`) and, only when there is something to report, the problems report of the build (`problems/problems-report.html`), with compilation errors and deprecation warnings. When the code does not compile, the tests do not run and the problems report is the only one.

When the suite passes, nobody needs the reports: uploading them only takes time and storage.

## Decision

Every job that runs a test suite ends with an `actions/upload-artifact` step, after `./gradlew <task>`:

- It uploads the whole `<project>/build/reports/` folder, without selecting subfolders.
- It has the condition `if: ${{ failure() }}`, so it runs only when a previous step of the job has failed.
- The artifact is named `<project>-<gradle task>-reports` (for example, `order-service-integrationTest-reports`), which is unique in each run. `github.job` is not used: it has the same value in every call to a reusable workflow.
- The path is written from the repository root: `defaults.run.working-directory` applies only to `run` steps, not to `uses` steps.

## Consequences

- A failure can be investigated from its reports, without reproducing it locally.
- The reports must be downloaded and unzipped to be read, and they expire with the artifact retention of the repository.
- Only the failed jobs use storage.
- The reports of a job that passes are lost, including the deprecation warnings of its problems report: they must be generated locally.
- Anyone who can read the repository on GitHub can download the reports. They include the output of the tests, so tests must not print real secrets.

## Examples

### Good: The reports uploaded only when the job fails

```yaml
- name: Execute tests
  run: ./gradlew ${{ inputs.gradle-task }}
- name: Upload reports
  if: ${{ failure() }}
  uses: actions/upload-artifact@v7
  with:
    name: ${{ inputs.working-directory }}-${{ inputs.gradle-task }}-reports
    path: ${{ inputs.working-directory }}/build/reports/
```

### Bad: No condition

```yaml
- name: Upload reports   # skipped when the tests fail, which is when the reports are needed
  uses: actions/upload-artifact@v7
```

### Bad: Uploaded also when the tests pass

```yaml
- name: Upload reports
  if: ${{ !cancelled() }}   # stores reports that nobody needs
  uses: actions/upload-artifact@v7
```

### Bad: The same artifact name in every job

```yaml
name: ${{ github.job }}-reports   # always test-reports in the reusable workflow: the uploads of the jobs of a run conflict with each other
```

### Bad: Only the test reports

```yaml
path: order-service/build/reports/tests/   # nothing is uploaded when the code does not compile
```

## Real world examples

- [.github/workflows/ms-testing.yml](../../../../../.github/workflows/ms-testing.yml)

## Related ADRs

- [ADR-0022: Separate test suites](../../../testing/0022-separate-test-suites.md)
- [ADR-0095: One job per test suite](0095-one-job-per-test-suite.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
