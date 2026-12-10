# ScopeLedger Codex submission evidence

| Session selection | Value |
| --- | -- |
| Model | `GPT-6.2 Sol` |
| Reasoning effort | `Light` |

I ran GPT-6.2 Sol at Light reasoning effort across turns. Light fit copy, palette, and doc updates well; next time I would step effort up for planning, GST/ownership wiring, and deploy debugging instead of burning turns at one setting.

## Delivery stages

| Stage | Work and evidence |
| --- | --- |
| Plan | [PLAN.md](PLAN.md) records the Maven and Vite setup, four delivery slices, JWT claims, and verification targets. |
| Build | `b58973d` added the full-stack MVP in [scopeledger-api/](scopeledger-api/) and [scopeledger-web/](scopeledger-web/). The flow covers client creation, proposal approval, milestone delivery, GST invoicing, PDF downloads, and monthly CSV export. An integration run caught an authorization failure during async CSV dispatch. A security configuration change fixed it, and the authenticated export passed in the rerun. |
| UI and palette | `63d7f1c` switched to top navigation. Subsequent UI work moved login to a light 7/5 desktop grid that stacks on mobile, changed forest green to stone, charcoal, and terracotta, then tightened spacing and added the State 36 invoice example. Login also gained optional fill-only demo buttons behind `VITE_SHOW_DEMO_CREDENTIALS=true`. The login UI is in [App.jsx](scopeledger-web/src/App.jsx), with styles in [styles.css](scopeledger-web/src/styles.css). |
| Dockerfile and CORS | `ed20b29` added the [Java 17 Dockerfile](scopeledger-api/Dockerfile), [Docker ignore rules](scopeledger-api/.dockerignore), API port configuration through `PORT`, exact-origin CORS through `CORS_ALLOWED_ORIGINS`, and the [Vercel SPA rewrite](scopeledger-web/vercel.json). The login header changed to India GST. |
| TiDB, Render, and Vercel deployment debugging | TiDB is identified in the submission request as part of the deployment debugging stage. The available Git history and visible chat contain no TiDB incident log, connection settings, or verification result. [README.md](README.md) documents Aiven MySQL setup and Render-side JDBC variables. The recorded Render/Vercel work covers the port binding, CORS allowlist, SPA deep links, and frontend API base URL. `ea2c549` records the deployed [Render API](https://scopeledger-api.onrender.com) and [Vercel frontend](https://scope-ledger-chi.vercel.app) URLs. The local records establish config behavior and document the URLs. They do not establish a successful TiDB connection or an end-to-end cloud smoke test. |

## Verification commands

Run the portable equivalents below from the repository root. The recorded Windows runs used `mvn.cmd` and `npm.cmd`. The Maven runs used a workspace dependency cache where needed.

```powershell
mvn -f scopeledger-api/pom.xml test
npm --prefix scopeledger-web run build
```

To reproduce both frontend demo flag scenarios with dependencies installed:

```powershell
$env:VITE_SHOW_DEMO_CREDENTIALS = 'true'
npm --prefix scopeledger-web run build
Remove-Item Env:VITE_SHOW_DEMO_CREDENTIALS
npm --prefix scopeledger-web run build
```

For the unset scenario, ensure local Vite environment files do not set the flag. The recorded unset build omitted the demo controls and seeded email addresses.

| Check | Recorded result |
| --- | --- |
| Maven tests | Two tests passed on H2 in MySQL compatibility mode. The same suite also passed against a disposable MySQL 8.0.45 instance during the MVP stage. After the Dockerfile/CORS changes the H2 suite passed again. |
| Frontend production build | Passed with the demo flag enabled and unset. The deployment-style build also passed with `VITE_API_BASE_URL` pointing at Render and `VITE_SHOW_DEMO_CREDENTIALS=false`. |
| Browser layout | Login, agency dashboard, and client dashboard passed horizontal overflow checks at 1280px and 390px after the navigation redesign. The later login layout fit above the fold at 1280×720 and had no horizontal overflow at 390px. |
| API port and CORS | A local H2-backed process served `/api/health` on `PORT=38181`. Two configured Vercel-style origins received HTTP 200 on preflight with matching allow-origin headers. An unlisted origin received HTTP 403. |
| Docker and cloud | Docker was unavailable for a local image build. No live cloud test or TiDB test is recorded here. |

## Submission file checks

```powershell
git log --oneline
git diff --check
git status --short
```
