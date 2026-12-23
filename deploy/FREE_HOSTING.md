# Free hosting: Vercel + Render + Neon

Cost: ₹0. No credit card needed for any of the three (as of November 2026).

```
Browser ──HTTPS──▶ Vercel (web app, free) ──/api──▶ Render (API, free, Singapore) ──▶ Neon (PostgreSQL, free, Singapore)
                                                          ▲
                              GitHub Actions ping every 10 min (keeps it awake)
```

| Piece | Free allowance | What it means for you |
|---|---|---|
| **Vercel** Hobby | Generous bandwidth; proxied requests time out after 120 s | Fast pages from anywhere. Hobby is for personal, non-commercial use. |
| **Render** free web service | 512 MB RAM, 0.1 CPU, 750 hours a month, sleeps after 15 min idle | Arth is tuned to fit (about 390 MB at peak). The keep-awake ping stops it sleeping. |
| **Neon** free Postgres | 1 GB storage, 100 compute-hours a month, sleeps after 5 min idle | Room for years of transactions for a few users. Arth lets it sleep when nobody is using it. |

Limits change. Check each provider's pricing page before relying on them.

## 0. Put the code on GitHub (needed by Render and Vercel)

Create an empty **private** repository on github.com (e.g. `arth`), then in the project folder:

```bash
git init && git add . && git commit -m "Arth"
```

```bash
git branch -M main && git remote add origin https://github.com/YOUR_NAME/arth.git && git push -u origin main
```

`.gitignore` already keeps `.env`, `node_modules` and build output out of the repository.

## 1. Database: Neon

1. Sign up at **neon.com** (GitHub login works).
2. **Create project** → name `arth`, Postgres 16 or newer, region **AWS Asia Pacific (Singapore)**.
3. On the project dashboard click **Connect**, turn **Connection pooling off**, and copy the connection string. It looks like
   `postgresql://neondb_owner:xxxx@ep-something-123456.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`

Keep it private: it's the key to your data.

## 2. API: Render

1. Sign up at **render.com** with GitHub.
2. **New → Blueprint** → choose your `arth` repository. Render reads `render.yaml` and proposes the `arth-api` service.
3. Fill in the prompted values:
   - `DATABASE_URL`: the Neon string from step 1.
   - `PUBLIC_URL`: leave blank for now (fill in after step 3).
   - `REGISTRATION_INVITE_CODE`: **required** — `render.yaml` sets `REGISTRATION_MODE=invite`, so sign-up is invite-only and the API refuses to start without a code. Pick a long, unguessable one (e.g. `openssl rand -hex 12`) and share it privately, only with people you want on the server.
4. **Apply**. The first build takes 5–10 minutes. When it says *Live*, open `https://arth-api.onrender.com/actuator/health` (your URL may differ). It should show `{"status":"UP"}`.

The database tables are created automatically on first start.

## 3. Web app: Vercel

1. Sign up at **vercel.com** with GitHub.
2. **Add New → Project** → import `arth`.
3. **Root Directory**: `frontend`. The framework is detected as Next.js.
4. **Environment Variables**: add `API_ORIGIN` = your Render URL, e.g. `https://arth-api.onrender.com` (no trailing slash).
5. **Deploy**. You get `https://arth-xxxx.vercel.app`. Open it and create **your** account first, using the invite code — the first account created is the app owner (the only one who can upload exchange price files), so register before inviting anyone else.
6. Back in Render → arth-api → Environment, set `PUBLIC_URL` to that Vercel address.

If you change `API_ORIGIN` later, redeploy on Vercel: it's read at build time.

## 4. Keep the API awake

In GitHub → your repo → **Settings → Secrets and variables → Actions → Variables → New repository variable**:
`ARTH_API_URL` = your Render URL. The `Keep API awake` workflow then pings it every 10 minutes. Check the
**Actions** tab after 10 minutes to see it working. GitHub sometimes delays scheduled runs, so after a quiet night the first page may take up to a minute.

Without the ping, Arth still works, but the first visit after 15 idle minutes waits about a minute while the API
wakes, and the evening stock-price refresh and hourly alerts only run while it's awake.

## 5. Bring your existing data (optional)

Your Mac's Docker database can be copied into Neon. In the project folder, with your local stack running:

```bash
docker compose exec -T db pg_dump -U arth -d arth --no-owner --no-acl -Fc > arth-local.dump
```

Then, **before** the first Render deploy (or after deleting Neon's tables), restore into Neon:

```bash
pg_restore --no-owner --no-acl -d "postgresql://...your Neon string..." arth-local.dump
```

Render upgrades the restored database to the latest version when it starts. If Render already created tables,
reset the database first in Neon (SQL editor: `DROP SCHEMA public CASCADE; CREATE SCHEMA public;`) and redeploy after restoring.

## Your own domain (optional)

Vercel → Project → Settings → **Domains** → add `arth.yourname.in` and create the DNS record it shows. HTTPS is automatic.
Update `PUBLIC_URL` on Render to match.

## Backups on the free plan

Neon keeps a short restore window on the free plan; don't treat it as a backup. Once a month, either:
- Arth → **Settings → Your data → Export** (full JSON), or
- from your Mac: `pg_dump "postgresql://...your Neon string..." -Fc -f arth-$(date +%F).dump`

## Good to know

- **Big imports:** a free API has a tiny CPU share. Import statements a few months at a time; a single file with thousands of rows can exceed Vercel's 120-second proxy limit. Re-importing a file is always safe: rows already there are skipped.
- **Updating:** push to `main` and both Render and Vercel redeploy automatically.
- **Outgrowing free:** move the API to Render's Starter plan (no sleep, more CPU), or the whole stack to one VPS with `docker-compose.prod.yml` (see `DEPLOY.md`).
- **E-mail (needed for "Forgot password" and e-mail alerts):** use Brevo's HTTPS API, not SMTP: Render's free plan blocks mail ports, so SMTP will time out. On Render -> arth-api -> Environment set `BREVO_API_KEY` (brevo.com -> SMTP & API -> API keys), `MAIL_FROM` (a sender verified in Brevo under Senders, domains & IPs -> Senders), and `PUBLIC_URL` (your Vercel address from step 3, no trailing slash). Redeploy, then check Render's logs for `E-mail enabled via Brevo` and test with "Forgot password" on the login page. Without this, "Forgot password" cannot send anything — reset links are never written to Render's logs, so e-mail setup is required, not optional, if anyone might forget a password.

## Rollout checklist (before inviting anyone)

`render.yaml` sets `REGISTRATION_MODE=invite`, `DEMO_ENABLED=false` and `API_DOCS_ENABLED=false`, but a
Blueprint update does not always overwrite environment variables that already exist on the service — so
verify the **actual values** in Render → arth-api → Environment, not just the file. (The backend's own
default registration mode is `open`, for local development and tests; production must set `invite`
explicitly, which `render.yaml` does.)

- [ ] **Invite-only sign-up:** `REGISTRATION_MODE=invite` and a long, private `REGISTRATION_INVITE_CODE`
      are set on Render. Open `/register` in a private window: it asks for an invite code, and a wrong
      code is rejected. Rotate the code (change it on Render and redeploy) if it ever leaks; existing
      accounts are unaffected.
- [ ] **You registered first:** your account is the earliest one, making you the app owner.
- [ ] **Demo off:** `DEMO_ENABLED=false`; the login page shows no demo-account button.
- [ ] **API docs off:** `API_DOCS_ENABLED=false`; `https://your-api.onrender.com/swagger-ui.html` and
      `/v3/api-docs` return 404.
- [ ] **`PUBLIC_URL` is the exact origin** users open Arth at — `https://arth-xxxx.vercel.app` (or your
      custom domain), with no path and no trailing slash. E-mail links are built from it.
- [ ] **Brevo sender verified:** `MAIL_FROM` is a sender verified in Brevo (Senders, domains & IPs →
      Senders), `BREVO_API_KEY` is set, Render's logs say `E-mail enabled via Brevo`, and a real
      "Forgot password" e-mail arrives (check spam) with a link on the correct domain. Reset links are
      never written to logs, so without working e-mail there is no password recovery.
- [ ] **Privacy/terms reachable:** `/privacy` and `/terms` open while logged out, and are linked from
      the login and register pages.
- [ ] **Backups scheduled:** Neon's free restore window is not a backup. Put a monthly reminder to run
      `pg_dump "$NEON_URL" -Fc -f arth-$(date +%F).dump` (keep the Neon connection string in an
      environment variable or password manager, not in shell history or the repo), and store the dump
      somewhere off the machine that made it, encrypted. A Settings → Your data JSON export is a useful
      second copy, but it is not a full database restore.
- [ ] **Restore tested:** once after setup, and then every few months, restore the latest dump into a
      throwaway database — never over production — and check it worked, e.g.
      `createdb arth_restore_test && pg_restore --no-owner --no-acl -d arth_restore_test arth-YYYY-MM-DD.dump`,
      then confirm the tables and a few row counts look right and drop the test database. An untested
      backup is a hope, not a backup.

## Troubleshooting

| Symptom | Fix |
|---|---|
| Vercel shows "Couldn't reach the server" | Render is asleep or still deploying: open the health URL, wait a minute, retry. Check `API_ORIGIN` has no trailing slash and starts with `https://`. |
| Render deploy fails with "Exited with status 137" | Out of memory. Make sure `JAVA_TOOL_OPTIONS` from `render.yaml` is set. |
| Render logs: `password authentication failed` or `SSL` errors | Re-copy the Neon string; it must end with `?sslmode=require`. |
| Signed in, then immediately signed out | `COOKIE_SECURE` must be `true` and you must use the `https://` Vercel address. |
| Neon says compute hours are used up | Something kept the database awake; check `HEALTH_CHECK_DB=false` and `DB_POOL_MIN_IDLE=0` on Render. |
