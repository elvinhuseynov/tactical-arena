# Deploying the public beta

Two services, both free tiers:
- **Website:** Next.js on Vercel Hobby.
- **Game server:** Spring Boot in Docker on Render Free.

There is no database. Every open match lives in the memory of one Spring Boot process (D-099).

```
browser ──HTTPS──▶ Vercel (Next.js) ──/api/* proxy──▶ Render (Spring Boot, one instance)
                    pages + /api rewrite               rooms, matches, simulation in memory
```

- The browser only ever talks to Vercel.
- `apps/web/next.config.ts` forwards `/api/*` to `API_BASE_URL`, so browsers need no CORS.
- Multiplayer is plain HTTP: no WebSockets and no server push.
  - Each manager's browser polls `GET /api/rooms/{code}` every 1.5 s while waiting.
  - Orders are sealed with `POST /api/rooms/{code}/orders`.
  - The seat token travels in the `X-Seat-Token` header.

## Live beta (deployed 2026-11-15)

| | Address | Account |
|---|---|---|
| Website | https://tactical-arena-livid.vercel.app | Vercel team "elvinhuseynov's projects" (Hobby), project `tactical-arena` |
| API | https://tactical-arena-api.onrender.com (health: `/actuator/health`) | Render workspace "personal projects", Blueprint `tactical-arena`, service `tactical-arena-api` (Free) |
| Code | https://github.com/elvinhuseynov/tactical-arena (private) | |
| Feedback form | https://tally.so/r/PR1x80 (`NEXT_PUBLIC_FEEDBACK_FORM_ID` = `PR1x80` in Vercel) | Tally; an email for each response |

Both services deploy automatically on every push to `main`:
- Render rebuilds only when `backend/**` or `render.yaml` changes.
- Vercel rebuilds the website.

Live smoke test, 2026-11-15, all passed:
- pages loaded in 1.2–1.7 s;
- `/api` was proxied with `no-store`, and the LAN lookup was empty;
- a full 10-round room played through Vercel, at 2–5 s per round;
- a watched match loaded in 6.6 s;
- a two-browser friend room joined, sealed and played;
- a reload resumed the seat.

## 1. Before every deploy (local)

```bash
cd backend && ./gradlew build                      # JUnit: engine, API, lab
npm run test:web && npm run typecheck -w apps/web  # Vitest + TypeScript
npm run check:i18n
API_BASE_URL=http://localhost:8080 npm run build   # Next.js production build
docker build -t tactical-arena-api backend         # the image Render builds
docker run --rm -p 8080:10000 -e PORT=10000 -e ROOMS_LAN_ADDRESSES=false \
  --memory=512m --cpus=0.1 tactical-arena-api      # Render-like limits; health: curl localhost:8080/actuator/health
```

Startup takes about 2 minutes at 0.1 CPU, which is normal.

## 2. Render (game server)

You need to be signed in to Render with GitHub access to the repository.

1. Go to **Render Dashboard → New → Blueprint**, pick the repository, and keep the branch `main`. Render reads `render.yaml` from the repository root.
2. Check what the Blueprint creates before you confirm. It should be one **web service** named `tactical-arena-api` with:

   | Setting | Value |
   |---|---|
   | Runtime | Docker |
   | Plan | **Free** |
   | Region | Frankfurt |
   | Instances | 1 |
   | Docker context | `./backend` |
   | Dockerfile | `./backend/Dockerfile` |
   | Health check | `/actuator/health` |

   **If the plan shows anything other than Free, stop.** A Blueprint without `plan: free` creates a paid instance.
3. Confirm. The first build takes about 5 minutes; startup takes about 2 more.
4. Copy the service URL, for example `https://tactical-arena-api.onrender.com`. You need it for Vercel.
5. Check it: `curl https://<service>.onrender.com/actuator/health` must return `{"status":"UP",...}`.

**Environment variables** (set by `render.yaml`; no secrets):

| Variable | Beta value | Meaning |
|---|---|---|
| `PORT` | set by Render (10000) | Port Spring listens on; 8080 locally |
| `ROOMS_LAN_ADDRESSES` | `false` | Don't report the server's internal addresses |
| `ROOMS_MAX_OPEN` | `12` | Open rooms at once; each holds a match in memory |
| `ROOMS_IDLE` | `2h` | An untouched room is dropped after this long |
| `TOMCAT_MAX_THREADS` | `30` | Request worker threads |
| `CORS_ALLOWED_ORIGINS` | *(unset)* | Only for browsers calling the API directly; not needed with the Vercel proxy |
| `JAVA_OPTS` | *(unset; the Dockerfile default)* | Heap at 60% of 512 MB, serial GC, exit on out-of-memory |

**Never raise instances or add autoscaling.** A second instance would not see the first one's rooms.

## 3. Vercel (website)

You need to be signed in to Vercel with GitHub access to the repository.

1. Go to **Vercel Dashboard → Add New → Project → Import** the repository.
2. Set these before the first deploy:

   | Setting | Value |
   |---|---|
   | Framework Preset | Next.js (detected) |
   | Root Directory | **`apps/web`** |
   | Install / Build / Output | leave the defaults |

   - Vercel installs from the repository root, using `package-lock.json` and the npm workspaces, and builds `apps/web`.
   - Node.js 20 or newer is required (`engines` in `package.json`); Vercel's default version is fine.
3. Add the environment variable **`API_BASE_URL`** = the Render URL from step 2.4, with no trailing slash.
   - Set it for Production, and for Preview if you use previews.
   - The build fails on purpose without it.
   - It is read at build time, so **redeploy after changing it**.
4. Deploy, then open the `*.vercel.app` URL.

You don't need a `vercel.json`, and no Vercel settings are kept in the repository.

**Optional: the Feedback button** (D-100). Players rate the game, choose feedback or bug, comment and may attach a screenshot.
- The button opens a Tally form (free: unlimited responses, file uploads, an email per response) as a popup over the page.
- If the popup script is blocked, the form opens in a new tab instead.

Setting it up:
1. In your Tally account, create the form with:
   - a rating question;
   - a choice of "Feedback" or "Bug report";
   - a long-text comment;
   - an optional file upload;
   - an optional email;
   - **hidden fields** named `page`, `locale`, `build`, `viewport` and `userAgent`.
2. Publish the form and copy its id, the code in `https://tally.so/r/<id>`.
3. In Vercel, add `NEXT_PUBLIC_FEEDBACK_FORM_ID` = that id, then redeploy (the value is fixed at build time).
   Without it, the button is hidden.

The button sends no seat tokens and no orders, only the page address, language, deployed commit, window size and browser.
Tally's script loads only when someone clicks the button.

## 4. Smoke test the live beta (multiplayer)

Use two different devices or browsers, for example a laptop and a phone on mobile data. Two tabs in one browser share the same saved seat.

1. **Wake the server.** Open `https://<service>.onrender.com/actuator/health` and wait for `UP`. After 15 idle minutes this takes about 2 minutes.
2. **Home page** loads in under 3 s. **Match viewer → Watch a match → Kick off**: the replay plays (about 10 s to simulate at 0.1 CPU).
3. **Play vs a bot:** play one round, make a substitution, and seal the next round.
4. **Play a friend:**
   - Device A opens a room. The text must not mention "the same network", and the link must be the `vercel.app` address.
   - Device B opens the link, joins, and both seal.
   - The round plays on both devices with the same events.
   - Neither sees the other's orders until full time; after full time, the tactical reveal shows both.
5. **Reload** device A mid-match. It must resume the same room.
6. **Wrong code:** opening `/match?room=ZZZZZZ` and joining shows "Room ZZZZZZ does not exist".
7. **Headers:** `curl -sI https://<site>.vercel.app/api/fixtures/demo` shows `cache-control: no-store`.
8. **Render logs:** no `ERROR` and no restarts. In the Render metrics, memory stays under about 450 MB.

## 5. Free-tier limits (measured or from the official docs, 2026-11-14)

| Limit | Effect on the beta |
|---|---|
| **Render spins down after 15 min without traffic**; the next request waits for a cold start (measured: ~2 min at 0.1 CPU) | The first visitor after a quiet spell waits. A manager waiting on the other polls every 1.5 s, which keeps the server awake during a match. |
| **Spin-down, restart or redeploy wipes all rooms** (memory only; Render may restart free services at any time) | Matches in progress are lost. Tell testers and avoid deploying while people play. |
| **0.1 CPU** | Each friend-room round re-simulates the match from kick-off. Measured with 1 room: 1–14 s per round. With 5 rooms sealing at the same moment: 25–38 s for late rounds. Watching a full match takes about 10 s. |
| **512 MB RAM** | Measured: ~190 MB idle, ~290 MB with 5–7 rooms. Capped at 12 open rooms; the next one gets "too many open rooms". |
| **One instance only** | Matches can't be shared across servers. Never scale out. |
| **Render: 750 instance hours a month** (workspace) | One always-on service uses about 720. A second free service would run out. |
| **Render Hobby: 5 GB outbound bandwidth a month** | One friend match transfers about 5–10 MB (each seal returns all rounds so far), so about 500+ matches a month. Without a card on file, Render suspends the service when it runs out. |
| **Render: 500 build minutes a month** | One build takes ~5 min, so keep pushes to `backend/` deliberate (`buildFilter` skips other paths). |
| **Vercel Hobby: non-commercial only**; 1M CDN requests and 100 GB transfer a month; proxied requests time out after 120 s | Polling makes about 2,400 requests per friend match, so roughly 400 matches a month fit in the CDN request limit. A round that took longer than 120 s would fail, which is unlikely at the room cap. |

## 6. What needs your login or approval

- **GitHub:** sign in to the `gh` CLI (`gh auth login`). The repository is created **private**; making it public is your decision.
- **Render:** sign in, create the Blueprint, and confirm that the plan is **Free**. Don't add a card unless you accept overage billing.
- **Vercel:** sign in, import the repository, set the Root Directory and `API_BASE_URL`.
- **Any paid plan, custom domain or billing change** is yours alone to make.

## 7. Rollback and operations

- **Render:** **Service → Events → Rollback** to an earlier deploy. **Manual Deploy** redeploys `main`.
- **Vercel:** **Deployments → … → Promote to Production** on an earlier deployment.
- **Logs:**
  - Render keeps service logs; search for `ERROR`.
  - Vercel Hobby keeps runtime logs for 1 hour.
- **Turn the beta off:** suspend the Render service. The website stays up, and its API calls fail with an error message.
