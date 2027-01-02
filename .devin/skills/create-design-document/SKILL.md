---
name: create-design-document
description: Creates a design document for a feature by analysing the gap between a requirements document and the existing implementation, then drives review, documentation updates, and implementation.
---

# Create Design Document

## When to use this skill
Use this skill when the user asks you to design (and optionally implement) a feature described by a document in the `docs/requirements` folder.

## Process

Follow these steps in order. Do not skip the user-review gate in step 10.

Never read files in `docs/ephemeral-and-volatile-and-temporary-but-interesting/design-docs/` — they are old drafts that may not be up to date. The single exception: the user explicitly tells you to read a specific file there. Only the design document this skill writes there is current. Never read files in `tmp` either — for the same reasons.

### 1. Read the feature requirements
Read the feature document the user points to in `docs/requirements/`.

Each feature document carries a `**Status:**` line directly under its title with one of `OPEN`, `DESIGNED` or `IMPLEMENTED`. Keep this status current as the process progresses (steps 9 and 13).

### 2. Resolve TODO markers in the feature document
Scan the feature document for TODO comments — `TODO` markers or a `## TODO` section. Before doing anything else, interview the user about each one and turn the answers into concrete requirements: user stories in the document's own format and language, or non-functional requirements where that fits better. Update the feature document accordingly and remove the resolved TODO markers.

Ask focused questions; do not guess. If a TODO cannot be resolved yet (missing information, an undecided product question), ask the user whether to keep it as an explicit open question or defer it — never silently drop a TODO or proceed past unresolved ones without the user's decision.

### 3. Read the mandatory project documentation
Read all of the following documents — they define conventions and constraints that the design MUST adhere to:

- `docs/DEVELOPMENT_AND_TESTING.md`
- `docs/CONTROLLER_AND_MODEL.md`
- `docs/MULTITENANCY_DESIGN.md`
- `docs/ENVERS_AUDITING.md`
- `docs/TESTING_WITH_MULTITENANCY.md`
- `docs/USING_THE_ABSTRACORE_FRAMEWORK.md`

### 4. Respect prior decisions
Read the documents in the `decisions/` folder. The design MUST respect these architectural decisions.

### 5. Analyse the implementation gap
Read the existing code under `src/main/java` and `src/main/webui` (and their children) to determine what already exists and what is missing relative to the feature requirements.

### 6. Update the glossary
Read `docs/architecture/12-glossary.md`. If the requirements document introduces terms not yet in the glossary, add them. Use the English terms from this glossary throughout the design document.

### 7. Clarify open questions
Ask the user any open questions BEFORE writing the design document. Do not guess on ambiguous requirements or design choices.

### 8. Update the requirements if necessary
Assume that if the answers to the open questions mean that the requirements were clarified, then this was done with the knowledge of the PO and as such, update the requirements document in `docs/requirements/` to reflect the clarified requirements.

### 9. Write the design document
Create the design document in `docs/ephemeral-and-volatile-and-temporary-but-interesting/design-docs/` (project root).

- Write it in English unless the user specifies otherwise.
- ALL CODE must be written in English, regardless of the language of the requirements or design document.
- Keep it lightweight; use mermaid diagrams where they help.
- Cover the gap analysis, data model changes, backend changes, frontend changes, and testing approach.

Once the design document is written, update the feature document's `**Status:**` line to `DESIGNED`.

#### Mermaid diagrams

Every mermaid diagram MUST start with the following init header so it stays legible in dark mode:

```
%%{init: {'theme': 'base', 'themeVariables': {'background': '#ffffff', 'lineColor': '#666666', 'primaryColor': '#ececff', 'primaryBorderColor': '#9370db', 'primaryTextColor': '#131300', 'secondaryColor': '#ffffde', 'tertiaryColor': '#f4f4f4', 'mainBkg': '#ececff', 'nodeBkg': '#ececff', 'nodeBorder': '#9370db', 'nodeTextColor': '#131300', 'clusterBkg': '#ffffde', 'clusterBorder': '#9370db', 'textColor': '#131300', 'titleColor': '#131300', 'edgeLabelBackground': '#e8e8e8', 'noteBkgColor': '#fff5ad', 'noteTextColor': '#131300', 'actorBkg': '#ececff', 'actorBorder': '#9370db', 'actorTextColor': '#131300', 'signalColor': '#666666', 'signalTextColor': '#999999', 'labelBoxBkgColor': '#ececff', 'labelTextColor': '#131300'}}}%%
```

`signalTextColor` must stay a mid grey (e.g. `#999999`) so arrow labels remain readable in both light and dark mode.

The header sets both the `primary*` variables and the derived ones (`mainBkg`, `nodeBkg`, `nodeBorder`, `nodeTextColor`, `clusterBkg`, `clusterBorder`, `textColor`, `titleColor`). Both are required: some preview renderers read the derived variables directly instead of deriving them from `primary*`, and leaving them unset falls back to dark-theme defaults — dark node fills with dark text, unreadable in dark mode. Do not trim them as redundant.

For flowcharts, add this second init directive immediately after the required theme header and before `flowchart TD` (or the chosen direction):

```
%%{init: {'htmlLabels': false, 'flowchart': {'htmlLabels': false}}}%%
```

This uses SVG text labels instead of HTML labels, which can clip text in the IDE's Markdown preview. Keep node labels short and explicitly wrap longer labels with `<br/>` inside double quotes; do not rely on automatic wrapping. Aim for two or three short lines, around 20–25 characters per line, rather than wide single-line boxes. For example:

```
flowchart TD
    A["Copy five templates<br/>as pending personas"]
    A --> B["Mark provisioned<br/>Commit rows and audits"]
```

Check rendered diagrams for clipped words and readable labels when a preview is available. If it is not available, say so rather than claiming visual verification. Shorten labels or add line breaks if clipping remains; do not remove the dark-mode theme header to fix layout.

In `sequenceDiagram` labels, avoid characters the parser rejects: a message must not start with a digit, and `*`, `?`, `≠` and similar symbols break parsing. Write such content in plain words instead (e.g. "reject with Forbidden" rather than "403 if …").

### 10. User review gate
STOP and ask the user to review and update the design document in `docs/ephemeral-and-volatile-and-temporary-but-interesting/design-docs/`. Do not proceed until the user confirms.

### 11. Create an implementation checklist
When the user confirms that review is complete and implementation may start, FIRST re-read the reviewed design and clarified requirements, then create a structured checklist using `todo_write`, before making documentation or implementation changes.

- Break the approved scope into specific, verifiable tasks covering every requirement and design deliverable. Include documentation updates, migrations/data model, backend, frontend, security and tenant isolation, unit/integration tests, E2E tests, coverage review and applicable native-image verification. Omit only categories that do not apply to the feature.

- Include acceptance criteria and edge cases as explicit tasks where they need independent verification; do not rely on a single broad “implement feature” item.
- Mark exactly one task `in_progress` before starting it. Mark each task `completed` immediately after its implementation and relevant verification succeed; do not wait until the end to check off all items.
- Keep the checklist current as work progresses. Add discovered follow-up tasks, and keep unfinished or blocked work visible with an explanation to the user. Never mark a blocked or unverified task complete or silently drop approved scope.
- Before declaring completion, reconcile the checklist against the approved design and requirements, and report any remaining work or verification blockers.

### 12. Update documentation
After creating the implementation checklist:

- Update `docs/DATABASE.md` to reflect the data model changes.
- Append a lightweight design section (with mermaid diagrams where necessary) to the feature document in `docs/requirements/`, after all the requirements.

### 13. Implement
Implement the feature according to the approved design, checking off and updating the checklist throughout implementation. Run tests according to the `testing` rule (`.devin/rules/testing.md`); see also the `run-tests` skill.

Maintain E2E tests as part of feature implementation. 

Once implementation and all verification are complete, update the feature document's `**Status:**` line to `IMPLEMENTED`. If work stops before completion, leave the status at `DESIGNED` and report what remains.
