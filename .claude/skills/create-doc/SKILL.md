---
name: create-doc
description: Use this skill to record a technical decision, convention or pattern as an ADR when it has been discussed in the current conversation and is not yet covered by the existing ADRs (root docs/adrs/ or a microservice's docs/adrs/). Triggers when a plan was rejected or corrected because of a missing convention, when the user explicitly asks to document a decision, or when a recurring pattern emerges that should become a standing agreement.
version: 2.0.0
---

# create-doc

Create or update Architecture Decision Records (ADRs) based on the current conversation, so that decisions do not have to be repeated in future conversations.

## When to use

- A plan was rejected or corrected because it did not follow a convention that is not documented.
- The user explicitly asks to document a decision or convention.
- A recurring pattern or decision emerges that should become a standing agreement.

## Before starting

Read these ADRs; they define the rules this skill applies:

- `docs/adrs/documentation/0001-adr-format.md`: file naming, required sections and writing rules.
- `docs/adrs/documentation/0002-adr-scope-and-precedence.md`: root vs microservice ADRs and precedence.
- `docs/adrs/documentation/0003-adr-categories-and-folder-structure.md`: category folders, subcategories and numbering.

## Steps

1. Identify the decisions, conventions or patterns from the conversation that should be recorded. Break them down to single features or aspects; each one becomes its own ADR.
2. Decide the scope of each decision:
   - Applies to every microservice: root `docs/adrs/`.
   - Applies to a single microservice: `<microservice>/docs/adrs/`.
   - If the scope is not clear from the conversation, ask the user.
3. Choose the category folder (and subcategory, if needed) following ADR-0003:
   - Reuse an existing category before creating a new one (`architecture/`, `infrastructure/`, `testing/`, `documentation/`, ...).
   - Create a subcategory only when it groups several ADRs about a distinct subtopic. Nest as many levels as needed to reach a specific external dependency (technology or library), such as `infrastructure/api/rest/`, but never below it.
   - In a microservice, use the same category names as the root when the topic matches.
4. Look for existing ADRs on the same topic, in the root ADR tree and in the target microservice ADR tree, starting with the matching categories:
   - If an ADR covers the topic and the decision is the same, improve it (clarity, examples, real world examples) without changing the decision.
   - If the decision changes an existing ADR, update that ADR in place (Decision, Context, Consequences and Examples), following ADR-0001. Do not create a new ADR that supersedes it; `Superseded by` is only for ADRs replaced as a whole by others.
   - If a microservice ADR contradicts a root ADR, state it explicitly in Context and link the root ADR in Related ADRs as overridden, following ADR-0002.
5. Pick the next number: the highest number in the whole target ADR root (all categories and subcategories) plus one. Name the file `NNNN-short-kebab-case-title.md`.
6. Write the ADR following the structure in ADR-0001 exactly, in this order: Status, Context, Decision, Consequences, Examples (Good and Bad), Real world examples, Related ADRs.
7. Show the user the target file path (including category) and a summary of the decision, and wait for confirmation before writing.
8. Update the ADR index in the root `CLAUDE.md`, under the right scope and category.

## Rules

- Write everything in English.
- Do not use emojis anywhere.
- One decision per ADR; never bundle several decisions into one file.
- Record conventions, patterns and technology choices, not individual classes. If a class (for example, a value object) just applies an existing convention, do not create a new ADR; add it to that ADR's Real world examples only if it shows a way of applying the decision that the current examples do not.
- Keep ADRs concise and narrowly scoped to a single feature or aspect. If a topic has several related aspects (for example, table naming, nullability and varchar lengths), create one ADR per aspect and link them in Related ADRs instead of writing one broad ADR.
- When improving an existing ADR that covers several aspects, propose splitting it.
- State the decision as clear, actionable rules, not as a discussion.
- Include concrete good and bad examples, with code blocks when applicable.
- In Real world examples, link only to files that exist in the repository; use `None yet.` otherwise. List 2 to 4 representative files, each showing a different way of applying the decision, not every file that follows it (ADR-0001).
- Do not duplicate a root decision inside a microservice folder.
