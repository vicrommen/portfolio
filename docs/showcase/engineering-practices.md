# Engineering practices

How decisions and conventions are recorded and shared.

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
- Decisions are never silently rewritten: a changed decision gets a new ADR and the old one is marked as superseded.

### How to verify

1. Browse the ADRs by category:

   ```bash
   find docs/adrs -name "*.md" | sort
   ```

2. Open any ADR and check that it follows the structure defined in ADR-0001.
3. Compare the ADR index in `CLAUDE.md` with the files in `docs/adrs/`.

## Related ADRs

- [ADR-0001: ADR format and documentation standard](../adrs/documentation/0001-adr-format.md)
- [ADR-0002: ADR scope and precedence](../adrs/documentation/0002-adr-scope-and-precedence.md)
- [ADR-0003: ADR categories and folder structure](../adrs/documentation/0003-adr-categories-and-folder-structure.md)
- [ADR-0004: README and showcase pages](../adrs/documentation/0004-readme-and-showcase-pages.md)
