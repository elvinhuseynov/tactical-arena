# Tactical Arena — web client

Next.js 16 (App Router) + Chakra UI v3. During the engine spike this is a skeleton only:

- `/` shows spike status.
- `/dev/pitch` draws the fixture's 22 footballers from the Spring API's public projection (`GET /api/fixtures/demo`).

The client never invents positions or outcomes. `src/lib/api.ts` refuses any payload that carries private fields (`activeOrders`, `rngState`, …), as a second line of defence for order secrecy.

```bash
npm run dev -w apps/web     # needs the API: npm run api (from the repo root)
npm run test -w apps/web    # Vitest
```

Set `API_BASE_URL` if the API is not on `http://localhost:8080`.
