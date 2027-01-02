---
name: create-feature-document
description: Creates a new feature requirements document in docs/requirements by interviewing the user about an end-to-end process and writing German user stories in the project's Connextra/Gherkin format.
---

# Create Feature Document

## When to use this skill
Use this skill when the user asks you to capture a new feature or idea as a requirements document in `docs/requirements/`. The output is a feature document of user stories — design and implementation are handled later by the `create-design-document` skill.

## Process

Follow these steps in order. Do not skip the user-review gate in step 8.

### 1. Read the folder rules and format documentation
Read all of the following — they define the mandatory format:

- `docs/requirements/AGENTS.md`
- `docs/requirements/meta-user-story-format.md`
- `docs/requirements/README.md`

Skim one or two recent feature documents (e.g. the highest-numbered `NN-feature-*.md`) to match tone, story granularity and conventions.

### 2. Check the glossary and quality targets
- Read `docs/architecture/12-glossary.md` and use its English-established terms (translated consistently into German) throughout the document. If the feature introduces new domain terms, propose adding them to the glossary.
- Read `docs/architecture/10-quality-requirements.md`. If the feature affects a listed quality scenario, reference or honour it; if it needs a new measurable target, flag that to the user rather than silently editing the quality chapter.

### 3. Interview the user about the feature
Ask focused questions until the feature can be written as one end-to-end process. Do not guess on scope, actors or business rules. Cover at least:

- The trigger and goal: who starts the process and what outcome they want.
- The actors: use the role vocabulary already established in the existing documents (e.g. *Website-Betreiber*, *Plattformbetreiber*, *Kunde*, *Person, deren Daten auf einer analysierten Website erscheinen*) — never a generic „Benutzer".
- Happy path, validations, edge cases and failure behaviour.
- Non-functional requirements (security, privacy, cost, performance, auditability) that belong to this feature.
- Boundaries: what explicitly belongs to other features — reference them with links instead of duplicating their requirements.

Iterate with the user until the stories are clear. If a point cannot be decided yet, keep it as an explicit `- **TODO**` marker inside the relevant story — never silently drop an open question.

### 4. Choose the file name
Use `NN-feature-<kebab-english-slug>.md` where `NN` is the next two-digit sequence number after the highest existing `NN-feature-*.md` file in `docs/requirements/`.

### 5. Write the feature document in German
Feature documents MUST be written in German (see `AGENTS.md`). Structure:

```markdown
# Feature: <German title>

**Status:** OPEN

<One-paragraph German summary of the end-to-end process, like the existing documents.>

## Stories

### <Story name>

**Als** <Rolle> **möchte ich** <Ziel>, **damit** <Nutzen>.

- **Gegeben** <Ausgangslage>,
- **Wenn** <Aktion>,
- **Dann** <Ergebnis>.
- **Hinweis:** <optional: constraints, cross-references, detail that doesn't fit Gherkin>
- **TODO** <optional: explicitly open point>

**Nicht-funktionale Anforderungen:** <optional bullet list after a story's criteria>
```

Rules:

- Keep the fixed German phrases exactly: **„Als"**, **„möchte ich"**, **„damit"** and **„Gegeben"**, **„Wenn"**, **„Dann"**.
- Each story follows the Connextra format and carries testable Gherkin acceptance criteria, per `meta-user-story-format.md`.
- The document describes exactly one end-to-end process — split unrelated concerns into a separate feature document instead.
- Use `**Hinweis:**` bullets for constraints and detail that don't fit Gherkin, and a `**Nicht-funktionale Anforderungen:**` bullet list for quality requirements attached to a story.
- Cross-reference other features as `[Feature NN](NN-feature-slug.md)`; link supporting documents like `standard-personas.md` or `what-is-a-persona.md` where relevant.
- Do NOT write a `## Design` section — that is appended later by the `create-design-document` skill.
- Status: `OPEN` for a complete requirements document; `DRAFT — <kurzer Grund>` only if it remains a rough sketch with unresolved TODOs (see `11-feature-tier-upgrade.md`).
- If a mermaid diagram genuinely helps, apply the same dark-mode init header and label rules as the `create-design-document` skill.

### 6. Apply the INVEST check
Verify each story against the INVEST criteria in `meta-user-story-format.md` (Independent, Negotiable, Valuable, Estimable, Small, Testable). Split or rework stories that fail, and confirm remaining concerns with the user.

### 7. Update supporting files if needed
- If the feature introduces a reusable supporting concept, create a supporting document next to `standard-personas.md` and link it from `docs/requirements/README.md` (README and `meta-user-story-format.md` stay in English).
- Do not add the feature itself to `README.md` — it lists supporting documents only.

### 8. User review gate
STOP and ask the user to review the new feature document. Do not proceed to design or implementation — that is the job of the `create-design-document` skill once the user confirms the requirements.
