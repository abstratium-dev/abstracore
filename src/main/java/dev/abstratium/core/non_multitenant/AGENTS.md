The entity classes and REST endpoints in this package DO NOT conform to the design
principles in the document docs/MULTITENANCY_DESIGN.md. The same rules as in
`dev.abstratium.non_multitenant/AGENTS.md` apply here: classes in this package must
only be created when the user provides explicit requirements for cross-tenant
(cross-organisation) data that is intentionally not bound to a tenant.

## Contents

- `entity/Contact` — public contact form submissions. Anonymous visitors cannot be
  assigned to an organisation, and submissions are read by the site operator, so the
  `T_contact` table deliberately has no `@TenantId` column.
- `boundary/publik/ContactResource` — `POST /public/contact`, the write-only endpoint
  that accepts those submissions.
- `service/ContactService` — persists submissions and notifies the operator by mail.

## Approved Exceptions (Usage Outside This Package)

**This table is to be kept up to date!**

| Class | References | Justification |
|-------|-----------|---------------|
| `dev.abstratium.core.filter.RateLimitInterceptor` | — | generic rate limiting only; does not reference entity types |

Any new usage of classes in this package from outside it must be added to the table
above with a justification, and approved by the chief architect.
