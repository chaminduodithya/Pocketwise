# Pocketwise Remote MCP Server (Vercel)

Stateless **Streamable HTTP** MCP server with **OAuth 2.1 (PKCE S256)**, **Personal Access Tokens (PATs)**, per-user scoping, rate limiting, audit logging, and a Connected Apps management portal.

## Endpoints
- `POST /mcp` — Streamable HTTP MCP endpoint (returns `401` with `WWW-Authenticate: Bearer resource_metadata=...` when unauthenticated)
- `GET /health` — Health and configuration readiness check
- `GET /.well-known/oauth-protected-resource` — RFC 9728 Protected Resource Metadata
- `GET /.well-known/oauth-protected-resource/mcp` — RFC 9728 path-scoped metadata
- `GET /.well-known/oauth-authorization-server` — RFC 8414 Authorization Server Metadata
- `POST /oauth/register` — RFC 7591 Dynamic Client Registration (rate-limited, exact `redirect_uri`, expiring clients)
- `GET|POST /oauth/authorize` — OAuth 2.1 consent screen (Firebase Auth Email/Password + Google) & PKCE code issuance
- `POST /oauth/token` — `authorization_code` (PKCE S256 + RFC 8707 `resource`) and rotating `refresh_token` exchange
- `POST /oauth/revoke` — RFC 7009 immediate revocation for OAuth grants/refresh tokens or PATs
- `GET /apps` — Connected Apps & PAT web portal
- `GET|POST /api/apps` — Firebase ID-token-authenticated REST API used by `/apps` and the Pocketwise Android app

## Scopes
- `pocketwise:read` — `get_financial_summary`, `list_transactions`, `list_goals`, `list_installments`, `list_categories`
- `pocketwise:write` — `add_transaction`, `mark_installment_paid`, `delete_transaction`, `delete_goal`, `update_profile`
- `pocketwise:danger` — `reset_all_data` only (never checked by default; also requires `confirm=true`)

## Environment Variables (Vercel)
See `.env.example` for placeholders. Never commit real secrets.
- `FIRESTORE_DATABASE_ID`
- `FIREBASE_SERVICE_ACCOUNT_JSON`
- `OAUTH_JWT_SECRET` (random 32+ chars, e.g. `openssl rand -base64 48`)
- `PUBLIC_BASE_URL` (e.g. `https://your-project.vercel.app`)
- `FIREBASE_WEB_API_KEY`, `FIREBASE_WEB_AUTH_DOMAIN`, `FIREBASE_PROJECT_ID` (public Firebase Web App config for browser sign-in)
- Optional: `MCP_RATE_LIMIT_PER_MIN` (default `60`), `OAUTH_CLIENT_TTL_DAYS` (default `90`)
- Legacy transition (keep until OAuth/PAT testing passes): `ALLOWED_USER_UID`, `MCP_API_TOKEN`

## Local Checks
```bash
npm install
npm run typecheck
npm run build:scripts
npm test
```
