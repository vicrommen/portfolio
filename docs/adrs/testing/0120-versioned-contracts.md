# ADR-0120: Versioned contracts

## Status

Accepted

## Context

The consumer generates a contract and the producer verifies it ([ADR-0119](0119-contract-tests.md)), in independent builds and in jobs that run in parallel on different machines ([ADR-0095](../infrastructure/ci/github-actions/0095-one-job-per-test-suite.md)). The producer needs the contract before its tests run, and it must be the current one: verified against an old contract, a producer passes its tests and breaks its consumer.

- A job that generates the contracts before the others delays them, and leaves the producer without contracts on a developer machine.
- A job that commits the generated contracts needs write permissions, and GitHub runs no checks on what it commits with the token of the workflow.
- A Pact Broker is one more service to run, made for services in different repositories.

## Decision

- Contracts are committed in `contracts/`, in the root of the repository, one file per consumer and provider, `<consumer>-<provider>.json`. They are generated, never edited by hand.
- The tests of a consumer generate its contracts in its own `build/pacts`, from scratch, never in `contracts/`. Each consumer declares two tasks:
  - `updateContracts` copies them to `contracts/` and deletes the ones that it no longer generates, without touching those of other consumers.
  - `checkContracts` fails if the committed contracts are not the generated ones. It always runs after `contractTest`, so it needs no step of its own in the pipeline.
- The `pre-commit` hook in `.githooks/` runs `updateContracts` for each consumer whose contract tests or build files are in the commit, and adds the contracts to it. It is enabled once per clone with `git config core.hooksPath .githooks`.
- The hook is a convenience and the check is the guarantee: nothing depends on the hook being enabled.
- A producer declares `contracts/` as an input of its `contractTest` task, so a changed contract is verified again.

## Consequences

- The producer always has the contracts, in any order of the jobs, even if two services consume from each other.
- A changed contract is seen in the pull request, next to the change that caused it.
- An outdated contract fails in the build of the consumer, locally and in the pipeline, with the command that updates it.
- The hook generates the contracts from the working tree: if part of the changes of a contract test is left out of the commit, the pipeline finds the difference, not the hook.
- Running a single contract test with `--tests` generates incomplete contracts when the suite has several, and `checkContracts` fails: `updateContracts` must be run with the whole suite.
- An upgrade of Pact changes the contracts, which contain its version.

## Examples

### Good: A changed contract in the same commit as its test

```text
 contracts/inventory-service-catalog-service.json
 inventory-service/src/contractTest/.../ProductCreatedPayloadContractTest.java
```

### Good: An outdated contract

```text
> Task :checkContracts FAILED
> The contracts are out of date: run ./gradlew updateContracts and commit them
```

### Bad: The tests write in the committed folder

```groovy
systemProperty 'pact.rootDir', file('../contracts').path   // always up to date on the machine that runs them: nothing to compare with
```

### Bad: The jobs of the producers wait for those of the consumers

```yaml
catalog-contract-test:
  needs: inventory-contract-test   # a cycle as soon as inventory-service produces for catalog-service
```

## Real world examples

- [inventory-service/build.gradle](../../../inventory-service/build.gradle): the tasks of a consumer.
- [catalog-service/build.gradle](../../../catalog-service/build.gradle): the contracts as an input of a producer.
- [.githooks/pre-commit](../../../.githooks/pre-commit): the hook.
- [contracts/inventory-service-catalog-service.json](../../../contracts/inventory-service-catalog-service.json): a contract.

## Related ADRs

- [ADR-0095: One job per test suite](../infrastructure/ci/github-actions/0095-one-job-per-test-suite.md)
- [ADR-0119: Contract tests](0119-contract-tests.md)
