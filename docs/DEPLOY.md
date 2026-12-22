# Deploying FitTrack for Free

Everything is pre-configured to deploy **100% free with no credit card** using **Render** (both backend + frontend) and optionally **TiDB Cloud Starter** for permanent MySQL storage.

---

## Step 1: Push Project to GitHub

```powershell
cd d:\FIT
git init
git add .
git commit -m "Initial FitTrack full-stack app (deploy-ready)"
git branch -M main
git remote add origin https://github.com/<your-username>/fittrack.git
git push -u origin main
```

---

## Step 2: Deploy Backend & Frontend on Render (1 Click)

1. Sign in to [https://render.com](https://render.com) with GitHub (no credit card needed).
2. Click **New → Blueprint**.
3. Select your `fittrack` repository — Render automatically reads [render.yaml](../render.yaml) and creates:
   - **`fittrack-api`** (Spring Boot Docker web service, free plan)
   - **`fittrack-web`** (Static HTML/CSS/JS site, free plan)
4. Click **Apply**. Wait ~3–5 minutes for the first Docker build.
5. Verify your API is live:
   ```
   https://<your-fittrack-api>.onrender.com/api/health
   ```
   Should return `{"status":"UP","service":"FitTrack - PowerFit Fitness Center API"}`.

---

## Step 3: Connect Frontend to Your Live Backend

1. Open [frontend/js/api.js](../frontend/js/api.js).
2. Change line 6 from:
   ```js
   const DEPLOYED_API_URL = null;
   ```
   to your actual Render backend URL (ending with `/api`):
   ```js
   const DEPLOYED_API_URL = "https://<your-fittrack-api>.onrender.com/api";
   ```
3. Commit and push to GitHub — Render auto-redeploys `fittrack-web` in ~15 seconds.
   *(Tip: Also set `CORS_ORIGINS` on `fittrack-api` to your exact frontend URL, e.g. `https://<your-fittrack-web>.onrender.com`, for stricter security.)*

---

## Step 4 (Optional): Switch from Demo DB to Permanent MySQL (TiDB Cloud)

By default `render.yaml` uses `SPRING_PROFILES_ACTIVE=demo` (embedded H2 MySQL-mode, auto-seeded, resets when the free container restarts). For **permanent data**:

1. Create a free cluster at [https://tidbcloud.com](https://tidbcloud.com) (**Starter** plan — permanent free, 5 GB, no credit card).
2. Create a database named `fittrack_db` and note your host, port (`4000`), username, and password.
3. In Render → **`fittrack-api` → Environment**, update:
   - Remove (or clear) `SPRING_PROFILES_ACTIVE`
   - Add `DB_URL` = `jdbc:mysql://<tidb-host>:4000/fittrack_db?sslMode=REQUIRED&serverTimezone=Asia/Kolkata`
   - Add `DB_USERNAME` = `<your-tidb-user>`
   - Add `DB_PASSWORD` = `<your-tidb-password>`
4. Save changes — Render restarts and Hibernate automatically creates all 11 tables and seeds initial data!

---

## Alternative Frontend Hosts (Optional)
- **Netlify:** Connect repo → Base directory: `frontend`, Publish directory: `.` (uses [frontend/netlify.toml](../frontend/netlify.toml))
- **Vercel:** Connect repo → Root directory: `frontend`, Framework preset: `Other` (uses [frontend/vercel.json](../frontend/vercel.json))

---

## Free-Tier Notes
- Render free web services sleep after **15 minutes** of inactivity; the first request wakes them in ~20–30 seconds.
- Use a free pinger like [UptimeRobot](https://uptimerobot.com) or [cron-job.org](https://cron-job.org) on `/api/health` every 10–14 minutes if you want faster responses during demo hours.
- JVM memory is capped in [backend/Dockerfile](../backend/Dockerfile) (`-Xmx340m`) to run safely inside Render's 512 MB free container.
