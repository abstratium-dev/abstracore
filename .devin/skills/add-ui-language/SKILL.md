---
name: add-ui-language
description: Adds a new UI language — generates the translation catalogues, localised standard content, and all wiring needed in the Angular frontend, the Quarkus backend, tests and docs.
---

# Add UI Language

## When to use this skill
Use this skill when the user wants the application to support an additional UI language (e.g. French, Italian). English (`en`) and German (`de`) already exist — use them as the reference implementation.

## Principles

- English is the canonical source: every `messages*.ts` file defaults to English; every Java `TEMPLATES_EN` list is the canonical text. **Only the English texts need to be read as translation input** — the other catalogues are themselves translations and add no information; use them only as the structural template for a new file, never as the source text. Translate every entry — never drop keys (missing keys silently fall back to English anyway, but that is a bug, not a feature).
- **Language codes are BCP 47 tags** — the same international standard everywhere (selector, API, database, report prompts). Two granularities are supported: a bare language (`de`, `fr`) and language+region for variants like Swiss German (`de-CH`) or Brazilian Portuguese (`pt-BR`). Never invent custom codes like `ch_DE`.
- The backend stores and forwards tags opaquely (`ReportService.normalizeLanguage`), and report prompts pass the tag to the model as a BCP 47 tag — so no backend enum or mapping change is needed beyond the places listed below.
- LLM-facing strings stay English only — only *content* (UI strings, standard personas, Berichtsvorgaben) gets translated. Classes like `ReportPrompts` must never contain more than one language's strings; the deterministic fallback report is intentionally English too.

## Frontend checklist (`src/main/webui/src/app/`)

1. **Framework catalogue** — copy `core/i18n/messages_de.ts` to `core/i18n/messages_<lang>.ts` for the file structure (it is a partial `Translation<typeof messages>`), and translate the English values of `core/i18n/messages.ts`.
2. **Framework i18n service** — in `core/i18n/i18n.service.ts`:
   - extend `export type Language = 'en' | 'de'` with the new tag,
   - extend the `messages$` computed so the new catalogue is selected,
   - extend `setLanguage`'s guard and `initialLanguage`'s browser-preference matching to accept the tag.
3. **Application catalogue** — copy `messages_de.ts` to `messages_<lang>.ts` and translate every key of `messages.ts` (the full application text catalogue).
4. **Application wiring** — in `application-i18n.ts`, import the new translation and add it to `createCatalogue(messages, { de: german, … })`.
5. **Language selector** — in `header/header.component.html`, add an `<option value="xx">` with the language's own name (like `Deutsch`).

## Backend checklist (`src/main/java/dev/abstratium/`)

6. **Standard personas** — `organisation/service/DefaultPersonas.java`: add a `TEMPLATES_<LANG>` list translating `TEMPLATES_EN` (name, goals, behaviours, needs, research sources) and pick it in `copies(String language)`.
7. **Standard Berichtsvorgaben** — `organisation/service/DefaultReportRequirements.java`: add `TEMPLATES_<LANG>` with translations of all four `*_EN` documents and pick it in `copies(String language)`. The canonical English texts are in `docs/requirements/standard-berichtsvorgaben.md` — the `*_DE` texts need not be read.
8. **Provisioning language pick** — `organisation/service/OrganisationProvisioningService.java`: the `lang` selection (`"de".equals(language) ? "de" : "en"`) must recognise the new tag so its orgs get translated copies instead of English ones. For a region tag like `de-CH`, decide whether it shares the `de` copies or gets its own template list.

No change needed: `ReportService.normalizeLanguage` passes any tag through; `ReportPrompts` tells the model the BCP 47 tag verbatim (no name mapping, English-only strings); `ReportGenerator`, `TaskExecutor` and `SafetyCheckService` prompts are all English-only by design.

## Tests

11. `core/i18n/i18n.service.spec.ts` and `i18n-ui.spec.ts` — extend for the new language (selection, persistence, catalogue composition).
12. `e2e-tests/tests/language.spec.ts` — add a spec covering the new browser locale and explicit selection.
13. `ReportPromptsTest` — adjust `unknownLanguageTagsPassThroughSoNewLanguagesNeedNoChange` if it uses the new tag, and keep `systemPromptAppendsFormatRulesWithTheBcp47Tag` in sync with the tag format.

## Docs

14. Mention the new supported language in `docs/architecture/08-crosscutting-concepts.md` (internationalisation) and `docs/architecture/12-glossary.md` if they enumerate languages.
15. `docs/requirements/standard-personas.md` and `standard-berichtsvorgaben.md` stay English — add a one-line note that translations live in `DefaultPersonas`/`DefaultReportRequirements` if not already stated.

## Verify

- `mvn test` (backend + Angular) — never `ng test`.
- Manually select the language in the header and check that both catalogues render translated, and that a fresh sign-in provisions standard personas and Berichtsvorgaben in it.
