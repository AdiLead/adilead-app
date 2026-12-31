# AdiLead Frontend

Next.js 16 App Router + TypeScript + Tailwind.

```bash
cp .env.example .env.local
npm install
npm run dev   # http://127.0.0.1:34127
```

Set `NEXT_PUBLIC_API_BASE_URL` to the Spring Boot base URL (local default `http://127.0.0.1:43127`) or `/api-proxy`. When using `/api-proxy`, set `API_PROXY_TARGET` to the Spring origin.

Production split frontend on Render: `NEXT_PUBLIC_API_BASE_URL=/api-proxy` and `API_PROXY_TARGET=https://api.adilead.com`. Root directory `frontend`, build `npm install && npm run build`, start `npm start`.
