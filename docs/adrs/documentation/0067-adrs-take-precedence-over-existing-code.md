# ADR-0067: ADRs take precedence over existing code

## Status

Accepted

## Context

Existing code does not always follow the ADRs: it may have been written before a decision was recorded or changed, or it may break a decision by mistake. Taking it as the reference for how to write new code copies those deviations into the new code, and they spread unnoticed. For example, tests that check values with inline `assertThat` instead of an assertions class ([ADR-0021](../testing/0021-custom-assertions.md)) lead to new tests written the same way.

## Decision

- To decide how code is implemented, the ADRs take precedence over the existing code. Existing code is an example of how the ADRs are applied only where it follows them.
- When existing code contradicts an ADR, new code follows the ADR.
- Every discrepancy found between an ADR and existing code is reported to the user, naming the file and the ADR it contradicts.

## Consequences

- Deviations in existing code do not spread to new code.
- The user learns about every deviation and decides when to fix it.
- Writing code requires reading the applicable ADRs, not only the code around it.

## Examples

### Good: The new code follows the ADR, and the discrepancy is reported

```text
New test: checks the response with OrderResponseAssertions.assertRepresents (ADR-0021).
Reported: PostgreSqlOrderQueryRepositoryIntegrationTest uses inline assertThat, against ADR-0021.
```

### Bad: The new code copies the existing code

```java
// Copied from the test next to it, which already breaks ADR-0021
assertThat(response.status()).isEqualTo("PENDING");
```

## Real world examples

None yet.

## Related ADRs

- [ADR-0001: ADR format and documentation standard](0001-adr-format.md)
- [ADR-0002: ADR scope and precedence](0002-adr-scope-and-precedence.md)
