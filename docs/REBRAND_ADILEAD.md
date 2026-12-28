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
| Service names in `render.yaml`, `fly.toml` and the Northflank guide | A new name can create a second service | See below |
| `leadorbit-meta-verify` default token | Meta webhook verification | Set `META_WEBHOOK_VERIFY_TOKEN` and update Meta at the same time |
| `LeadOrbitGamingApp` and `LeadOrbitUserAds` | The real names in Meta's dashboard | Rename in Meta first, then update the docs |
| Authenticator app label (`TotpService`) | Part of sign-in; codes do not depend on it | Change it for new enrolments. Existing entries keep the old label |
| `lead_event_source` sent to Meta | Meta groups lead-quality events by it | Agree a cut-over date with whoever runs the ads |
| `leadorbit.dev/problems/*` and the `leadorbit.app` referer | API contract and AI provider attribution | Change once an AdiLead domain is confirmed |
| `leadorbitId` and `leadorbitRegionId` | Map and targeting data | Read both names before writing a new one |
| Default JWT and encryption secret for local use | Changing it makes local encrypted tokens unreadable | Leave it. Production must always set its own secrets |
| `spring.application.name` | `/api/v1/health` returns it as `app` | Change after checking that no monitor reads it |

## Render

Render matches Blueprint services by name, and removing a name from the file does not delete the old service. Changing `name: leadorbit` to `adilead-app` would therefore create a second service and leave the live one running outside the Blueprint.

Any change to `render.yaml` can also start a sync, and a sync overwrites dashboard settings that conflict with the file. Compare the dashboard with the file before editing it.

To rename the live service:

1. In the Render Dashboard, check whether the service shows the Blueprint icon.
2. If it does, turn **Auto Sync** off on the Blueprint's Settings page.
3. Rename the service to `adilead-app` in its Settings page.
4. Change the name in `render.yaml` to match, and merge it.
5. Run a manual sync only if Render's preview shows an update to the existing service. Stop if it shows a new one.

Do not expect the `onrender.com` address to change. Use a custom domain for an AdiLead address.
