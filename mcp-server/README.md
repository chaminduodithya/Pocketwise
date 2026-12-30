# Pocketwise Remote MCP Server (Vercel)

Stateless **Streamable HTTP** MCP server that connects **Meta Muse AI** to your Pocketwise **Firebase Firestore** database using Vercel's free Hobby tier (no credit card required).

## Tools Exposed
- `get_financial_summary` — Balance, current-month income/expenses/savings, 50/30/20 breakdown, active goals, pending Koko/Mintpay total
- `list_transactions` — Recent entries with optional type, category, and search filters
- `add_transaction` — Add an expense or income in LKR and update bank balance automatically (`Cash` skipped)
- `list_goals` — Active (or all) savings goals and progress
- `list_installments` — Upcoming or all Koko & Mintpay installments
- `mark_installment_paid` — Marks an installment paid, logs the expense, and updates balance atomically
- `list_categories` — Lists categories and 50/30/20 buckets
- `delete_transaction` — Deletes a transaction by ID and reverts its bank balance effect
- `delete_goal` — Deletes a savings goal by ID
- `reset_all_data` — Deletes all transactions, goals, and installments and resets balance/budget to 0 without reseeding (requires `confirm: true`)
- `update_profile` — Updates optional `displayName`, `bankName`, `bankBalance`, and `monthlySalaryBudget` fields on the user profile

## Deploy to Vercel (Free, No Card)

1. **Push this repo to GitHub** (make sure `mcp-server/` is included; never commit `.env` or any service account `.json` file).
2. **Import into Vercel**:
   - Go to [vercel.com/new](https://vercel.com/new) and sign in with GitHub.
   - Select this repository.
   - Set **Root Directory** to `mcp-server`.
   - Framework Preset: **Other**.
3. **Add Environment Variables** in Vercel:
   - `FIRESTORE_DATABASE_ID`: `ai-studio-android-pocketwi-1be478dc-d4b4-4b5c-8860-8f0a4d385865`
   - `ALLOWED_USER_UID`: Your User UID from Firebase Console → Authentication → Users
   - `MCP_API_TOKEN`: A random 40+ character secret string (save a copy for Muse AI)
   - `FIREBASE_SERVICE_ACCOUNT_JSON`: Full contents of the private key JSON from Firebase Console → Project Settings → Service Accounts → Generate new private key
4. **Click Deploy** and verify `https://<your-project>.vercel.app/health` returns `{"status":"ok",...}`.

## Connect in Muse AI

- Open Muse → **Settings → Connectors → Add custom connector**
- **Transport:** Remote Streamable HTTP
- **URL:** `https://<your-project>.vercel.app/mcp`
- **Auth:** Bearer token using the exact `MCP_API_TOKEN` you set in Vercel

## Note on Sync
Keep Pocketwise signed in with Google so changes sync between your phone and Firestore.
