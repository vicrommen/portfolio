# ADR-0105: Test result summaries

## Status

Accepted

## Context

The report artifacts ([ADR-0104](0104-test-report-artifacts.md)) hold every detail of a failed job, but they must be downloaded and unzipped to know which test failed. GitHub Actions shows the Markdown that a job writes to `$GITHUB_STEP_SUMMARY` on the page of the run, and Gradle already writes the results of each suite as JUnit XML in `build/test-results`.

Some actions publish the results as a check of the pull request instead. They need the `checks: write` permission, which the read-only token of a pull request from a fork does not have. A script of our own would be more code to maintain, and possibly another language in the repository.

## Decision

Every job that runs a test suite has a `test-summary/action` step, between `./gradlew <task>` and the upload of the reports:

- It reads `<project>/build/test-results/**/TEST-*.xml`, written from the repository root.
- It has the condition `if: ${{ !cancelled() }}`, so it runs whether the tests pass or fail.
- It keeps the default options: the totals, and a table with only the failed tests.

## Consequences

- The failed tests and their errors are visible on the page of the run, without downloading anything.
- No extra permissions are needed, so it also works in pull requests from forks.
- When the code does not compile there are no results and the summary shows no tests: the cause is in the log and in the problems report of the artifact.
- The totals are an image served by `svg.test-summary.com`: they are not shown if that service is down, but the table of failed tests is text.
- The pipeline depends on a third-party action, referenced by major version like the others ([ADR-0096](0096-job-toolchain-setup.md)): its owner can change the code that the tag runs.

## Examples

### Good: The results summarized whether the tests pass or fail

```yaml
- name: Execute tests
  run: ./gradlew ${{ inputs.gradle-task }}
- name: Summarize test results
  if: ${{ !cancelled() }}
  uses: test-summary/action@v2
  with:
    paths: ${{ inputs.working-directory }}/build/test-results/**/TEST-*.xml
```

### Bad: No condition

```yaml
- name: Summarize test results   # skipped when the tests fail, which is when the summary is needed
  uses: test-summary/action@v2
```

### Bad: A path relative to the project

```yaml
paths: build/test-results/**/TEST-*.xml   # working-directory does not apply to uses: no file is found
```

## Real world examples

- [.github/workflows/ms-testing.yml](../../../../../.github/workflows/ms-testing.yml)

## Related ADRs

- [ADR-0022: Separate test suites](../../../testing/0022-separate-test-suites.md)
- [ADR-0095: One job per test suite](0095-one-job-per-test-suite.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
- [ADR-0104: Test report artifacts](0104-test-report-artifacts.md)
