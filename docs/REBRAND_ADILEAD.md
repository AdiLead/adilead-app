# LeadOrbit to AdiLead: names we kept

The product is now AdiLead. The names below still say LeadOrbit because live users, saved data or outside services depend on them. Change each one in its own release, never with find and replace.

| Name | Why it stays | How to change it later |
|---|---|---|
| `lo_session` cookie, `lo_token` and `lo_org` browser storage | A rename signs everyone out | Read both names, write the new one, then drop the old one after the longest session has expired |
| `lo.campaignWizard.*` and `lo-studio-wizard-handoff:*` browser storage | A rename loses unfinished campaigns | Same approach: read both, write the new one |
| `lo_*` tables, policies and functions, and all existing migrations | Live data and access rules | New migrations only. There is no user benefit, so we recommend leaving them |
| `leadorbit-media` storage bucket | Saved photos and videos point to it | Create a new bucket, copy the files, update saved links, then change `SUPABASE_STORAGE_BUCKET` |
| `LEADORBIT_*` environment variables and `leadorbit.*` Spring settings | Already set on Render | Accept both names first, add the new values on Render, then remove the old names |
| Java package `com.leadorbit` and `LeadOrbitApplication` | Touches every Java file and conflicts with open branches | One mechanical pull request while no other branch is open |
| `leadorbit-tsaf.onrender.com` | Meta, Supabase and HeyGen call it | Add a custom domain, register its URLs with each service, then switch `APP_URL`, `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS` and `META_ADS_OAUTH_REDIRECT_URI` |
| Service names in `fly.toml` and the Northflank guide | A new name can create a second service | Rename on the host first, then here. The Render names have already changed: see below |
| `leadorbit-meta-verify` default token | Meta webhook verification | Set `META_WEBHOOK_VERIFY_TOKEN` and update Meta at the same time |
| `LeadOrbitGamingApp` and `LeadOrbitUserAds` | The real names in Meta's dashboard | Rename in Meta first, then update the docs |
| Authenticator app label (`TotpService`) | Part of sign-in; codes do not depend on it | Change it for new enrolments. Existing entries keep the old label |
| `lead_event_source` sent to Meta | Meta groups lead-quality events by it | Agree a cut-over date with whoever runs the ads |
| `leadorbit.dev/problems/*` and the `leadorbit.app` referer | API contract and AI provider attribution | Change once an AdiLead domain is confirmed |
| `leadorbitId` and `leadorbitRegionId` | Map and targeting data | Read both names before writing a new one |
| Default JWT and encryption secret for local use | Changing it makes local encrypted tokens unreadable | Leave it. Production must always set its own secrets |
| `spring.application.name` | `/api/v1/health` returns it as `app` | Change after checking that no monitor reads it |

## Render

The services were renamed in the Render Dashboard in December 2026, and `render.yaml` now uses the same names. The addresses did not change.

| Role | Old name | Name now | Address |
|---|---|---|---|
| Production | `leadorbit` | `adilead-app` | `leadorbit-tsaf.onrender.com` |
| Frontend only | `leadorbit-frontend` | `adilead-frontend` | `leadorbit-frontend.onrender.com` |

The staging service, `adilead-app-staging` (formerly `leadorbit-staging`), was removed from `render.yaml` in December 2026. It had never deployed successfully.

**Keep the names in `render.yaml` and the dashboard the same.** Render applies the file to [a service with the same name](https://render.com/docs/blueprint-spec#name). A name it does not find becomes a new service, and the old one [is not deleted](https://render.com/docs/infrastructure-as-code#deleting-resources).

### What a sync changes

- **Settings and variables with a `value` in the file:** the file wins. A sync [overwrites conflicting dashboard changes](https://render.com/docs/infrastructure-as-code#modifying-a-resource-outside-of-its-blueprint).
- **Variables marked `sync: false`:** [ignored when an existing Blueprint is updated](https://render.com/docs/blueprint-spec#prompting-for-secret-values), so saved secrets stay.
- **Variables that are not in the file:** [kept](https://render.com/docs/blueprint-spec#setting-environment-variables).

If no Blueprint is connected, `render.yaml` has no effect. Do not create one from this repo with the default options: Render [leaves the existing services alone and creates copies with a suffix](https://render.com/docs/infrastructure-as-code#replicating-a-blueprint).

### Removing a service

Remove it from `render.yaml` and sync first, then delete it in the dashboard. [Removing it from the file does not delete it](https://render.com/docs/infrastructure-as-code#deleting-resources), and a service deleted while still in the file comes back on the next sync.

### Changing `render.yaml` safely

1. In the Render Dashboard, open the Blueprint's Settings page and set **Auto Sync** to **No**.
2. Compare the dashboard with the file, and copy any dashboard change you want to keep into the file.
3. Merge. Each service with auto-deploy on still redeploys as usual, because that is separate from the Blueprint sync.
4. Preview the sync with the [Render CLI](https://render.com/docs/cli-reference#blueprints-plan): `render blueprints plan <blueprint-id>`. This applies nothing.
5. Stop if the plan creates a service or asks for secret values. When you approve a plan, any secret left blank is saved as blank.
6. If the plan only updates the existing services in ways you expect, run `render blueprints approve <blueprint-id>`.
