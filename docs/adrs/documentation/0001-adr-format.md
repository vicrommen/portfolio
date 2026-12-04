# ADR-0001: ADR format and documentation standard

## Status

Accepted

## Context

This repository is a portfolio made of several microservices, each potentially built with a different technology stack. Technical decisions must be recorded so that both developers and AI agents can apply them consistently without having to rediscover or repeat them in every conversation.

A single monolithic guidelines file is hard to review, hard to navigate, and forces readers to load everything to find one rule.

## Decision

Every technical decision is recorded as a standalone Architecture Decision Record (ADR) in Markdown.

- One decision per file. Never bundle several decisions into one ADR.
- ADRs are concise and narrowly scoped: each one should cover a single feature or aspect. Related aspects of the same topic are split into separate ADRs that link to each other in Related ADRs, instead of being grouped into one broad ADR. For example, database table naming, column nullability and varchar lengths are three ADRs, not one "database conventions" ADR.
- ADRs record decisions that apply across the code: conventions, patterns and technology choices. They do not document individual classes. A specific class (for example, a value object) does not get its own ADR when it simply applies an existing convention; it may be listed in the Real world examples of that convention's ADR instead. It only gets an ADR if it introduces a decision that no existing ADR covers.
- Real world examples list between 2 and 4 representative files, each one showing a different way of applying the decision. They are not an inventory: a new class that applies the decision in the same way as an existing example is not added. When there is only one file yet, it is the only example.
- Keep the text short. Include only what is needed to understand and apply the decision; leave out background that does not change how the decision is applied.
- Files are named `NNNN-short-kebab-case-title.md`, where `NNNN` is a zero-padded sequence number. Numbering and folder location are defined in [ADR-0003](0003-adr-categories-and-folder-structure.md).
- The title line is `# ADR-NNNN: Title`.
- All documentation is written in English.
- No emojis in headings or body text.
- Each ADR contains the following sections, in this order:

```markdown
# ADR-NNNN: Title

## Status

Proposed | Accepted | Deprecated | Superseded by [ADR-XXXX](XXXX-title.md)

## Context

The problem, forces and constraints that motivate the decision.

## Decision

The decision itself, stated as clear, actionable rules.

## Consequences

Positive and negative effects of applying the decision.

## Examples

### Good: Description of a good example

Code or text that follows the decision.

### Bad: Description of a bad example

Code or text that violates the decision.

## Real world examples

- Links to 2 to 4 representative files in the repository that follow the decision.

## Related ADRs

- Links to related ADRs, including the root ADR that a microservice ADR extends or overrides.
```

- Sections that do not apply (for example, Real world examples before any code exists) are kept and filled with `None yet.`
- An accepted ADR is not rewritten to change its decision. A new ADR is created and the old one is marked `Superseded by`.

Where ADRs live and how they take precedence is defined in [ADR-0002](0002-adr-scope-and-precedence.md).

## Consequences

- Readers and AI agents can load only the ADRs relevant to a task, reducing context and token usage.
- Each decision is independently reviewable in pull requests.
- The fixed structure keeps all ADRs consistent and complete.
- The history of decisions is preserved through superseding instead of editing.
- Narrow ADRs are short, easy to apply and can change independently without rewriting unrelated rules.
- Small decisions still require a full file, and a topic may be spread over several ADRs, which adds some overhead. The category folders and the Related ADRs section keep them discoverable.

## Examples

### Good: One decision per ADR with the full structure

```markdown
# ADR-0003: Use Gradle version catalogs for dependencies

## Status

Accepted

## Context

...

## Decision

...
```

### Bad: Several unrelated decisions in a single file

```markdown
# Project guidelines

## Architecture
We use hexagonal architecture...

## Testing
Use object mothers...

## Database
PostgreSQL with Flyway...
```

### Good: Related aspects of one topic split into focused ADRs

```text
docs/adrs/infrastructure/database/
    0008-table-naming.md
    0009-column-nullability.md
    0010-varchar-length.md
```

### Bad: Several related aspects grouped into one broad ADR

```markdown
# ADR-0008: Database conventions

## Decision

- Tables are named in plural snake_case...
- Columns are NOT NULL by default...
- Varchar columns always declare an explicit length...
```

## Real world examples

- This document follows the format it defines.

## Related ADRs

- [ADR-0002: ADR scope and precedence](0002-adr-scope-and-precedence.md)
- [ADR-0003: ADR categories and folder structure](0003-adr-categories-and-folder-structure.md)
