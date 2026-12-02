# Project overview

This repository is a technical portfolio made of several independent microservices. Each microservice may use a different technology stack to showcase different skills. Each microservice lives in its own top-level folder (for example, `order-service/`).

All code, documentation, commit messages and comments are written in English.

# README and showcase pages

`README.md` is the entry point for human readers (recruiters and evaluators). Each technology or skill listed there links to a page in `docs/showcase/` with verification steps. When a change adds, modifies or removes a technology or skill, update the README table and its showcase page in the same change, and run the verification steps before documenting them. See [ADR-0004](docs/adrs/documentation/0004-readme-and-showcase-pages.md).

# Architecture Decision Records

Technical decisions are recorded as ADRs.

- Root ADRs in `docs/adrs/` apply to every microservice.
- Microservice ADRs in `<microservice>/docs/adrs/` extend the root ADRs for that microservice.
- If a microservice ADR contradicts a root ADR, the microservice ADR takes precedence for that point only. Everything else in the root ADR still applies.
- ADRs are grouped in category folders (`architecture/`, `infrastructure/`, `testing/`, `documentation/`, ...), which may contain subcategory folders. Numbers are unique per ADR root, not per folder.
- See [ADR-0001](docs/adrs/documentation/0001-adr-format.md) for the ADR format, [ADR-0002](docs/adrs/documentation/0002-adr-scope-and-precedence.md) for scope and precedence, and [ADR-0003](docs/adrs/documentation/0003-adr-categories-and-folder-structure.md) for categories and numbering.
- Use the `create-doc` skill to record new decisions.

**Do not read all ADRs upfront.** When working on a task, use the index below to read only the ADRs relevant to it: the root ADRs plus those of the microservice you are working on, in the categories that match the task.

## ADR index

### Root (all microservices)

#### documentation

- [0001 - ADR format and documentation standard](docs/adrs/documentation/0001-adr-format.md)
- [0002 - ADR scope and precedence](docs/adrs/documentation/0002-adr-scope-and-precedence.md)
- [0003 - ADR categories and folder structure](docs/adrs/documentation/0003-adr-categories-and-folder-structure.md)
- [0004 - README and showcase pages](docs/adrs/documentation/0004-readme-and-showcase-pages.md)

#### platform

- [0005 - Use LTS runtime versions](docs/adrs/platform/0005-use-lts-runtime-versions.md)
- [0006 - Java 25 for Java microservices](docs/adrs/platform/0006-java-25.md)

### order-service

- None yet.
