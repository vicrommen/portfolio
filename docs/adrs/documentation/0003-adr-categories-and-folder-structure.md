# ADR-0003: ADR categories and folder structure

## Status

Accepted

## Context

As the number of ADRs grows, a flat folder makes it hard for developers and AI agents to find the decisions relevant to a task. Grouping ADRs by category lets readers go straight to the area they are working on (for example, only testing decisions when writing tests).

## Decision

ADRs are organized in category folders inside each ADR root (`docs/adrs/` and `<microservice>/docs/adrs/`):

- Every ADR lives inside a category folder; no ADR files are placed directly in an ADR root.
- Category folders are named in lowercase kebab-case after the technical area they cover. Reference categories:
  - `architecture/`: architectural styles, layering, module boundaries, domain modeling.
  - `infrastructure/`: databases, messaging, containers, deployment, external services.
  - `testing/`: testing strategy, test structure and tooling.
  - `documentation/`: how decisions and documentation are written and organized.
  - `platform/`: language and runtime versions.
- New categories may be created when an ADR does not fit any existing one. Reuse an existing category before creating a new one.
- A category may contain subcategory folders when it groups several ADRs about a clearly distinct subtopic (for example, `infrastructure/database/`). Do not create a subfolder for a single ADR unless more are clearly expected. Avoid nesting deeper than two levels below the ADR root.
- Microservice ADR roots use the same category names as the root when the topic matches, so that root and microservice ADRs on the same topic are easy to compare.
- Numbers are unique across the whole ADR root, including all its categories and subcategories, not per folder. The next ADR takes the highest existing number in that ADR root plus one. Moving an ADR to another category does not change its number.

## Consequences

- Readers can browse only the categories relevant to their task.
- ADR numbers stay stable and unambiguous within each ADR root, even if an ADR is moved between categories.
- Root and microservice ADRs on the same topic sit in parallel paths.
- Choosing a category requires judgment, and some ADRs may fit more than one; pick the category closest to the main subject of the decision.

## Examples

### Good: Categorized ADRs with numbering unique across the ADR root

```text
docs/adrs/
    architecture/
        0004-hexagonal-architecture.md
    documentation/
        0001-adr-format.md
        0002-adr-scope-and-precedence.md
        0003-adr-categories-and-folder-structure.md
    infrastructure/
        database/
            0005-relational-database.md
            0007-flyway-migrations.md
    testing/
        0006-object-mothers.md
```

### Bad: ADRs in the ADR root and numbering restarted per folder

```text
docs/adrs/
    0001-hexagonal-architecture.md
    testing/
        0001-object-mothers.md
    infrastructure/
        databases/
            postgres/
                migrations/
                    0001-flyway.md
```

## Real world examples

- [docs/adrs/documentation/](.)

## Related ADRs

- [ADR-0001: ADR format and documentation standard](0001-adr-format.md)
- [ADR-0002: ADR scope and precedence](0002-adr-scope-and-precedence.md)
