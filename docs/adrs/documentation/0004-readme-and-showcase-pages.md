# ADR-0004: README and showcase pages

## Status

Accepted

## Context

This repository is a portfolio. Its main human readers are recruiters and technical evaluators who want to see quickly which technologies and skills are demonstrated, and then check them first-hand. ADRs and `CLAUDE.md` are aimed at developers and AI agents and are not a good entry point for them.

## Decision

- The root `README.md` is the entry point for human readers. It is short and contains:
  - A one-paragraph description of the portfolio.
  - A link to the author's LinkedIn profile.
  - A table of technologies and skills with the columns: Technology / skill, Area, Used in, Details.
  - A short table of microservices.
  - Prerequisites to build and run the project.
- Every row of the technologies and skills table links to a showcase page in `docs/showcase/`, named in lowercase kebab-case after the technology or skill (for example, `docs/showcase/testcontainers.md`).
- Each showcase page covers one technology or skill and has these sections, in this order:
  - Overview: what it is and why it is used.
  - Where it is used: links to the files that demonstrate it.
  - How it is used: the relevant implementation details.
  - How to verify: step-by-step commands an evaluator can run, with the expected result of each step.
  - Related ADRs.
- Only technologies and skills actually demonstrated in the code are listed. A dependency that is declared but not yet used is not listed.
- Verification steps must be run before they are documented, so they are known to work.
- When a technology or skill is added, changed or removed in any microservice, the README table and the corresponding showcase page are updated in the same change.

## Consequences

- Evaluators get a quick overview from the README and can go deeper only into the topics they care about.
- Verification steps let evaluators confirm the claimed skills instead of taking them on trust.
- Listing only what is implemented keeps the portfolio credible.
- README and showcase pages must be maintained alongside the code, which adds work to every change that introduces a technology.

## Examples

### Good: Short README row linking to a showcase page with verification steps

```markdown
| Testcontainers | Integration testing | order-service | [Read more](docs/showcase/testcontainers.md) |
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
- [docs/showcase/testcontainers.md](../../showcase/testcontainers.md)

## Related ADRs

- [ADR-0001: ADR format and documentation standard](0001-adr-format.md)
