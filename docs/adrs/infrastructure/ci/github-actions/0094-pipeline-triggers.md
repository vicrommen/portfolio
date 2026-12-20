# ADR-0094: Pipeline triggers

## Status

Accepted

## Context

The tests of every project must pass before a change reaches `main` and after it lands there. Running them only on a developer machine depends on someone remembering to do it, and does not show the result to reviewers. GitHub Actions runs a workflow on the events it declares in `on`.

## Decision

- The test pipeline (`.github/workflows/PR-testing.yml`) runs on:
  - `pull_request` to `main`: every pull request is tested when it is opened and on every push to its branch.
  - `push` to `main`: every change that lands on `main`, including merges, is tested again.
  - `workflow_dispatch`: it can be run by hand from the Actions tab.
- Every job runs on every trigger. Running jobs only when the files of their project change is not applied yet.

## Consequences

- A pull request shows whether its tests pass before it is merged.
- A failure on `main` caused by the combination of several merged pull requests is detected.
- A change that only touches documentation or another project still runs every job, which costs runner time.

## Examples

### Good: The triggers of the test pipeline

```yaml
on:
  workflow_dispatch:
  pull_request:
    branches: ["main"]
  push:
    branches: ["main"]
```

### Bad: Tests run only by hand

```yaml
on: workflow_dispatch   # a pull request can be merged without its tests ever running
```

### Bad: Tests run on every push to any branch

```yaml
on: push   # a branch with an open pull request runs every job twice, and work in progress uses runner time
```

## Real world examples

- [.github/workflows/PR-testing.yml](../../../../../.github/workflows/PR-testing.yml)

## Related ADRs

- [ADR-0095: One job per test suite](0095-one-job-per-test-suite.md)
- [ADR-0096: Job toolchain setup](0096-job-toolchain-setup.md)
