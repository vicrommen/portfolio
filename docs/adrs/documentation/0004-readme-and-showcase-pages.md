# ADR-0004: README and showcase pages

## Status

Accepted

## Context

This repository is a portfolio. Its main human readers are recruiters and technical evaluators who want to see quickly which technologies and skills are demonstrated, and then check them first-hand. ADRs and `CLAUDE.md` are aimed at developers and AI agents and are not a good entry point for them.

## Decision

- The root `README.md` is the entry point for human readers. It is short and contains:
  - A one-paragraph description of the portfolio.
  - A link to the author's LinkedIn profile.
  - A table of technologies and skills, grouped in a few broad categories (for example, Testing or Domain-Driven Design) so that it stays short, with the columns: Category, Skills, Used in, Details.
  - A short table of microservices.
  - Prerequisites to build and run the project.
- Every row of the table is a category and links to one showcase page in `docs/showcase/`, named in lowercase kebab-case after the category (for example, `docs/showcase/testing.md`).
- Each showcase page covers one category: a one-line introduction, then one section per technology or skill, and a single Related ADRs section at the end. Each technology or skill section has these subsections, in this order:
  - Overview: what it is and why it is used.
  - Where it is used: links to the files that demonstrate it.
  - How it is used: the relevant implementation details.
  - How to verify: step-by-step commands an evaluator can run, with the expected result of each step.
- A new technology or skill is added as a section of an existing category page whenever it fits; a new category is only created when none fits.
- Only technologies and skills actually demonstrated in the code are listed. A dependency that is declared but not yet used is not listed.
- Verification steps must be run before they are documented, so they are known to work.
- Expected results never state totals that grow with the code, such as the number of tests, migrations or jobs: they name representative examples instead. A number is only written when it is the behaviour being verified, such as the partitions of a topic.
- When a technology or skill is added, changed or removed in any microservice, the README table and the corresponding category page are updated in the same change.

## Consequences

- Evaluators get a quick overview from a short README table and can go deeper only into the areas they care about.
- Verification steps let evaluators confirm the claimed skills instead of taking them on trust.
- Listing only what is implemented keeps the portfolio credible.
- Adding a test, a migration or a job does not make the expected results outdated.
- README and showcase pages must be maintained alongside the code, which adds work to every change that introduces a technology.

## Examples

### Good: Short README row for a category, linking to its showcase page with verification steps

```markdown
| Testing | Separate test suites, object mothers and custom assertions, Testcontainers | order-service | [Read more](docs/showcase/testing.md) |
```

### Good: An expected result that names examples, and a number that is the behaviour verified

```markdown
Expected: one row per migration, all with `success` as `t`. Among them, `20261206.1340 | create orders | t`.

Expected: `PartitionCount: 3`, `ReplicationFactor: 3`.
```

### Bad: An expected result with a total that grows with the code

```markdown
Expected: two rows, `create orders` and `create outbox events`.   # wrong as soon as a migration is added

Expected: `BUILD SUCCESSFUL`, with 55 cases.
```

### Bad: Long README that explains every technology inline

```markdown
## Testcontainers

Testcontainers is a library that... (several paragraphs)

## Kafka

We use Kafka for... (several paragraphs, but no code uses Kafka yet)
```

## Real world examples

- [README.md](../../../README.md)
- [docs/showcase/testing.md](../../showcase/testing.md)

## Related ADRs

- [ADR-0001: ADR format and documentation standard](0001-adr-format.md)
