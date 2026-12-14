# ADR-0002: ADR scope and precedence

## Status

Accepted

## Context

The portfolio contains several microservices built with different technologies. Most technical decisions are shared across all of them, but some microservices need to add their own decisions or deviate from a shared one because of their technology stack or purpose.

A clear rule is needed to know which ADRs apply to a given microservice and which one wins when two ADRs disagree.

## Decision

ADRs live in two levels:

- Root ADRs in `docs/adrs/` apply to every microservice in the repository.
- Microservice ADRs in `<microservice>/docs/adrs/` apply only to that microservice.

Microservice ADRs extend the root ADRs; they do not replace them:

1. When working on a microservice, apply all root ADRs plus all ADRs of that microservice.
2. A microservice ADR that covers a topic not addressed at root level simply adds to the root ADRs.
3. Only when a microservice ADR contradicts a root ADR does the microservice ADR take precedence, and only for the specific point in conflict. The rest of the root ADR still applies.
4. A microservice ADR that deviates from a root ADR must say so explicitly: it links the root ADR in Related ADRs and states in Context why the deviation is needed.
5. A decision that applies to every microservice belongs in the root, not duplicated in each microservice.

Both levels use the same category folder structure and each level has its own numbering, as defined in [ADR-0003](0003-adr-categories-and-folder-structure.md). To avoid ambiguity, a microservice ADR is referred to with its path, for example `order-service/docs/adrs/infrastructure/0001-...`.

## Consequences

- Shared decisions are written once and applied everywhere.
- Each microservice can adopt technology-specific decisions without affecting the others.
- Deviations are visible and justified, which makes them easy to review.
- Readers must check two folders to know the full set of rules for a microservice.

## Examples

### Good: Microservice ADR that extends and explicitly overrides a root ADR

Root `docs/adrs/infrastructure/database/0005-relational-database.md` decides PostgreSQL for persistence.

`catalog-service/docs/adrs/infrastructure/database/0001-document-database.md`:

```markdown
## Context

Root ADR-0005 mandates PostgreSQL. The catalog stores schemaless product
attributes and this service showcases a document database, so it deviates
from root ADR-0005 for persistence only. Migrations and naming rules from
the root ADRs still apply where relevant.

## Related ADRs

- Overrides: [Root ADR-0005: Relational database](../../../../../docs/adrs/infrastructure/database/0005-relational-database.md)
```

### Bad: Microservice ADR that silently contradicts a root ADR

```markdown
# ADR-0001: Use MongoDB

## Context

We need a database.

## Related ADRs

- None
```

### Bad: Copying a root decision into every microservice

```text
order-service/docs/adrs/infrastructure/0001-use-gradle.md
payment-service/docs/adrs/infrastructure/0001-use-gradle.md
```

## Real world examples

- None yet.

## Related ADRs

- [ADR-0001: ADR format and documentation standard](0001-adr-format.md)
- [ADR-0003: ADR categories and folder structure](0003-adr-categories-and-folder-structure.md)
- [ADR-0067: ADRs take precedence over existing code](0067-adrs-take-precedence-over-existing-code.md)
