# Engineering practices

How decisions and conventions are recorded and shared, and how every change is checked.

## Architecture Decision Records

### Overview

Every technical decision in this repository is recorded as an Architecture Decision Record (ADR): a short document that states the context, the decision and its consequences. ADRs make the reasoning behind the code explicit, so reviewers can see why something was built a certain way, not only how.

The ADRs also serve as instructions for AI coding agents: the repository includes a Claude Code skill that records new decisions as ADRs following the same rules.

### Where it is used

- [docs/adrs/](../adrs): root ADRs, which apply to every microservice.
- `<microservice>/docs/adrs/`: microservice-specific ADRs, which extend the root ones.
- [CLAUDE.md](../../CLAUDE.md): index of all ADRs for AI agents.
- [.claude/skills/create-doc/SKILL.md](../../.claude/skills/create-doc/SKILL.md): skill that creates and updates ADRs.

### How it is used

- Each ADR covers a single, narrowly scoped decision and follows a fixed structure: Status, Context, Decision, Consequences, Examples, Real world examples and Related ADRs ([ADR-0001](../adrs/documentation/0001-adr-format.md)).
- Root ADRs apply to all microservices. Microservice ADRs extend them and take precedence only where they contradict them ([ADR-0002](../adrs/documentation/0002-adr-scope-and-precedence.md)).
- ADRs are grouped by category (architecture, infrastructure, testing, documentation) for easy browsing ([ADR-0003](../adrs/documentation/0003-adr-categories-and-folder-structure.md)).
- A changed decision is updated in its own ADR, and the Git history keeps the previous one. An ADR is only marked as superseded when others replace it as a whole.

### How to verify

1. Browse the ADRs by category:

   ```bash
   find docs/adrs -name "*.md" | sort
   ```

2. Open any ADR and check that it follows the structure defined in ADR-0001.
3. Compare the ADR index in `CLAUDE.md` with the files in `docs/adrs/`.

## Continuous integration with GitHub Actions

### Overview

A GitHub Actions pipeline runs every test suite of every Java project on each pull request to `main` and on each push to `main`. A pull request shows whether its tests pass before it is merged, and a failure on `main` is detected as soon as a change lands there.

### Where it is used

- [.github/workflows/PR-testing.yml](../../.github/workflows/PR-testing.yml): the test pipeline, with one job per project and test suite, after checking the contracts.
- [.github/workflows/ms-testing.yml](../../.github/workflows/ms-testing.yml): the reusable workflow that every job calls, with the steps that run a suite.
- [Actions tab of the repository](https://github.com/vicrommen/portfolio/actions/workflows/PR-testing.yml): its runs and their results.

### How it is used

- Triggers: pull requests to `main`, pushes to `main`, and by hand from the Actions tab ([ADR-0094](../adrs/infrastructure/ci/github-actions/0094-pipeline-triggers.md)).
- One job per project and test suite (unit, contract, integration, end-to-end and architecture), so the failing suite is visible in the list of jobs and the suites run in parallel ([ADR-0095](../adrs/infrastructure/ci/github-actions/0095-one-job-per-test-suite.md)).
- The contracts between services are checked first: if one is outdated, no other job starts, so no producer is verified against an old contract ([ADR-0120](../adrs/testing/0120-versioned-contracts.md)).
- The jobs come from a matrix that lists every combination of project and suite; a failing suite does not cancel the others.
- The jobs share their steps through a reusable workflow, which receives the folder of the project and the Gradle task of the suite as inputs ([ADR-0106](../adrs/infrastructure/ci/github-actions/0106-reusable-test-workflow.md)).
- Each job runs from the folder of its project with the project's own Gradle wrapper: there is no build at the repository root, because the projects are independent.
- Each job installs Java 25 (Temurin) with `actions/setup-java`, and `gradle/actions/setup-gradle` caches Gradle between runs and validates the wrapper jar ([ADR-0096](../adrs/infrastructure/ci/github-actions/0096-job-toolchain-setup.md)).
- The integration and end-to-end jobs start their infrastructure with Testcontainers, using the Docker engine of the GitHub-hosted runner.
- Each job summarizes its test results on the page of the run, with the error of each failed test, using `test-summary/action` ([ADR-0105](../adrs/infrastructure/ci/github-actions/0105-test-result-summaries.md)).
- Each job that fails uploads the Gradle reports of its suite as an artifact named `<project>-<gradle task>-reports`: the HTML test report and, when Gradle generates it, the problems report with compilation errors and deprecation warnings ([ADR-0104](../adrs/infrastructure/ci/github-actions/0104-test-report-artifacts.md)).

### How to verify

1. List the jobs of the pipeline:

   ```bash
   grep 'project:.*suite:' .github/workflows/PR-testing.yml
   ```

   The output shows one line per project and test suite, such as `project: order-service, suite: e2e`, which runs as the job `order-service-e2e-test`. A project has a job only for the suites it has.

2. Open the [runs of the pipeline](https://github.com/vicrommen/portfolio/actions/workflows/PR-testing.yml) and select the latest run on `main`. Its jobs are green, each one with its own log.

3. Run the same suites locally, from the folder of a project, for example:

   ```bash
   cd order-service
   ./gradlew test architectureTest   # no Docker needed
   ./gradlew integrationTest endToEndTest   # requires Docker
   ```

## Related ADRs

- [ADR-0001: ADR format and documentation standard](../adrs/documentation/0001-adr-format.md)
- [ADR-0002: ADR scope and precedence](../adrs/documentation/0002-adr-scope-and-precedence.md)
- [ADR-0003: ADR categories and folder structure](../adrs/documentation/0003-adr-categories-and-folder-structure.md)
- [ADR-0004: README and showcase pages](../adrs/documentation/0004-readme-and-showcase-pages.md)
- [ADR-0094: Pipeline triggers](../adrs/infrastructure/ci/github-actions/0094-pipeline-triggers.md)
- [ADR-0095: One job per test suite](../adrs/infrastructure/ci/github-actions/0095-one-job-per-test-suite.md)
- [ADR-0096: Job toolchain setup](../adrs/infrastructure/ci/github-actions/0096-job-toolchain-setup.md)
- [ADR-0104: Test report artifacts](../adrs/infrastructure/ci/github-actions/0104-test-report-artifacts.md)
- [ADR-0105: Test result summaries](../adrs/infrastructure/ci/github-actions/0105-test-result-summaries.md)
- [ADR-0106: Reusable test workflow](../adrs/infrastructure/ci/github-actions/0106-reusable-test-workflow.md)
- [ADR-0120: Versioned contracts](../adrs/testing/0120-versioned-contracts.md)
