import type { FirebaseWebConfig } from "./firebase.js";
import {
  SCOPE_DESCRIPTIONS,
  escapeHtml,
  sanitizeJsonForScriptTag,
  type PocketwiseScope,
} from "./oauth-config.js";

const BASE_STYLES = `
  :root {
    --sky-top: #dceef7;
    --sky-mid: #eef6fa;
    --bg: #f6f8f9;
    --card: #ffffff;
    --ink: #0f172a;
    --muted: #64748b;
    --line: rgba(15, 23, 42, 0.08);
    --primary: #0f172a;
    --primary-fg: #ffffff;
    --accent: #2563eb;
    --danger: #dc2626;
    --danger-bg: #fef2f2;
    --danger-line: #fecaca;
    --ok: #16a34a;
    --ok-bg: #f0fdf4;
  }
  * { box-sizing: border-box; }
  html, body {
    margin: 0;
    padding: 0;
    min-height: 100%;
    font-family: Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    color: var(--ink);
    background: linear-gradient(180deg, var(--sky-top) 0%, var(--sky-mid) 34%, var(--bg) 72%);
    -webkit-font-smoothing: antialiased;
  }
  .wrap {
    max-width: 480px;
    margin: 0 auto;
    padding: 36px 20px 56px;
  }
  .wrap.wide { max-width: 680px; }
  .brand {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 18px;
    font-weight: 600;
    font-size: 16px;
    letter-spacing: -0.01em;
  }
  .brand-dot {
    width: 28px;
    height: 28px;
    border-radius: 10px;
    background: linear-gradient(135deg, #2563eb 0%, #38bdf8 100%);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    font-weight: 700;
  }
  .card {
    background: var(--card);
    border: 1px solid var(--line);
    border-radius: 26px;
    padding: 24px;
    box-shadow: 0 18px 45px rgba(15, 23, 42, 0.06);
    margin-bottom: 16px;
  }
  h1 {
    margin: 0 0 6px;
    font-size: 22px;
    font-weight: 600;
    letter-spacing: -0.02em;
  }
  h2 {
    margin: 0 0 8px;
    font-size: 16px;
    font-weight: 600;
    letter-spacing: -0.01em;
  }
  p.lead {
    margin: 0 0 18px;
    color: var(--muted);
    font-size: 14px;
    line-height: 1.5;
  }
  .meta-pill {
    display: inline-block;
    padding: 4px 10px;
    border-radius: 999px;
    background: #eff6ff;
    color: #1d4ed8;
    font-size: 12px;
    font-weight: 500;
    margin-bottom: 12px;
    word-break: break-all;
  }
  .scope-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
    margin: 14px 0 18px;
  }
  .scope-item {
    display: flex;
    gap: 12px;
    align-items: flex-start;
    padding: 12px 14px;
    border: 1px solid var(--line);
    border-radius: 16px;
    background: #fafcfd;
  }
  .scope-item.danger {
    background: var(--danger-bg);
    border-color: var(--danger-line);
  }
  .scope-item input[type="checkbox"] {
    width: 18px;
    height: 18px;
    margin-top: 2px;
    accent-color: var(--primary);
    flex-shrink: 0;
  }
  .scope-item.danger input[type="checkbox"] {
    accent-color: var(--danger);
  }
  .scope-title {
    font-size: 14px;
    font-weight: 600;
    margin-bottom: 2px;
  }
  .scope-desc {
    font-size: 12.5px;
    color: var(--muted);
    line-height: 1.45;
  }
  .field {
    margin-bottom: 12px;
  }
  label.field-label {
    display: block;
    font-size: 12px;
    font-weight: 500;
    color: var(--muted);
    margin-bottom: 6px;
    text-transform: uppercase;
    letter-spacing: 0.06em;
  }
  input[type="email"], input[type="password"], input[type="text"], select {
    width: 100%;
    padding: 12px 14px;
    border-radius: 14px;
    border: 1px solid rgba(15, 23, 42, 0.14);
    font: inherit;
    font-size: 14px;
    color: var(--ink);
    background: #fff;
  }
  button {
    font: inherit;
    font-size: 14px;
    font-weight: 500;
    border-radius: 999px;
    padding: 12px 18px;
    border: none;
    cursor: pointer;
    min-height: 46px;
    transition: transform 0.12s ease, opacity 0.12s ease;
  }
  button:active { transform: scale(0.98); }
  button:disabled { opacity: 0.55; cursor: not-allowed; }
  .btn-primary { background: var(--primary); color: var(--primary-fg); width: 100%; }
  .btn-secondary {
    background: #f1f5f9;
    color: var(--ink);
    width: 100%;
    border: 1px solid var(--line);
  }
  .btn-danger {
    background: var(--danger-bg);
    color: var(--danger);
    border: 1px solid var(--danger-line);
    padding: 8px 14px;
    min-height: 38px;
    font-size: 13px;
  }
  .btn-row { display: flex; gap: 10px; }
  .btn-row > button { flex: 1; }
  .notice {
    padding: 12px 14px;
    border-radius: 14px;
    font-size: 13px;
    line-height: 1.45;
    margin: 12px 0;
    background: #f1f5f9;
    color: var(--ink);
  }
  .notice.error { background: var(--danger-bg); color: var(--danger); border: 1px solid var(--danger-line); }
  .notice.ok { background: var(--ok-bg); color: #166534; border: 1px solid #bbf7d0; }
  .hidden { display: none !important; }
  .divider {
    text-align: center;
    font-size: 12px;
    color: var(--muted);
    margin: 12px 0;
  }
  .user-bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    padding: 10px 14px;
    border-radius: 14px;
    background: #f8fafc;
    border: 1px solid var(--line);
    margin-bottom: 16px;
    font-size: 13px;
  }
  .user-bar button {
    padding: 6px 12px;
    min-height: 34px;
    font-size: 12px;
    width: auto;
  }
  .item-row {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 12px;
    padding: 14px 0;
    border-bottom: 1px solid var(--line);
  }
  .item-row:last-child { border-bottom: none; padding-bottom: 0; }
  .item-name { font-weight: 600; font-size: 14px; margin-bottom: 3px; }
  .item-meta { font-size: 12.5px; color: var(--muted); line-height: 1.45; }
  .token-box {
    background: #0f172a;
    color: #f8fafc;
    border-radius: 14px;
    padding: 12px 14px;
    font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    font-size: 12.5px;
    word-break: break-all;
    margin: 10px 0;
  }
  .muted { color: var(--muted); font-size: 13px; }
  .chip {
    display: inline-block;
    padding: 2px 8px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 500;
    background: #f1f5f9;
    color: #334155;
    margin-right: 4px;
    margin-top: 4px;
  }
  .chip.danger { background: var(--danger-bg); color: var(--danger); }
`;

function renderAuthBlock(firebaseConfig: FirebaseWebConfig | null): string {
  if (!firebaseConfig) {
    return `
      <div class="notice error">
        <strong>Firebase web sign-in is not configured yet.</strong><br>
        Set <code>FIREBASE_WEB_API_KEY</code>, <code>FIREBASE_WEB_AUTH_DOMAIN</code>, and <code>FIREBASE_PROJECT_ID</code> in your Vercel project environment variables to enable browser sign-in.
      </div>
    `;
  }
  return `
    <div id="auth-section">
      <div class="field">
        <label class="field-label" for="email-input">Email</label>
        <input id="email-input" type="email" autocomplete="username" placeholder="you@example.com" />
      </div>
      <div class="field">
        <label class="field-label" for="password-input">Password</label>
        <input id="password-input" type="password" autocomplete="current-password" placeholder="Your Pocketwise password" />
      </div>
      <button id="email-signin-btn" class="btn-primary" type="button">Sign in with Email</button>
      <div class="divider">or</div>
      <button id="google-signin-btn" class="btn-secondary" type="button">Continue with Google</button>
    </div>
    <div id="user-bar" class="user-bar hidden">
      <span id="user-email">Signed in</span>
      <button id="signout-btn" class="btn-secondary" type="button">Sign out</button>
    </div>
  `;
}

function renderFirebaseScripts(firebaseConfig: FirebaseWebConfig | null): string {
  if (!firebaseConfig) return "";
  return `
    <script src="https://www.gstatic.com/firebasejs/10.14.1/firebase-app-compat.js"></script>
    <script src="https://www.gstatic.com/firebasejs/10.14.1/firebase-auth-compat.js"></script>
  `;
}

export function renderErrorPage(title: string, message: string): string {
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>${escapeHtml(title)} — Pocketwise</title>
  <style>${BASE_STYLES}</style>
</head>
<body>
  <div class="wrap">
    <div class="brand"><span class="brand-dot">P</span> Pocketwise</div>
    <div class="card">
      <h1>${escapeHtml(title)}</h1>
      <p class="lead">${escapeHtml(message)}</p>
      <a href="/apps" style="color:var(--accent);font-size:14px;text-decoration:none;font-weight:500;">Go to Connected Apps &rarr;</a>
    </div>
  </div>
</body>
</html>`;
}

export interface ConsentPageParams {
  clientId: string;
  clientName: string;
  clientSource: "dcr" | "cimd";
  clientUri?: string;
  redirectUri: string;
  state?: string;
  resource: string;
  codeChallenge: string;
  requestedScopes: PocketwiseScope[];
  dangerRequested: boolean;
  firebaseConfig: FirebaseWebConfig | null;
}

export function renderConsentPage(params: ConsentPageParams): string {
  const safeClientName = escapeHtml(params.clientName);
  const safeRedirectHost = escapeHtml(
    (() => {
      try {
        return new URL(params.redirectUri).origin;
      } catch {
        return params.redirectUri;
      }
    })()
  );

  const scopeHtml = params.requestedScopes
    .map((scope) => {
      const info = SCOPE_DESCRIPTIONS[scope];
      const isDanger = Boolean(info.danger);
      // Never pre-check pocketwise:danger by default
      const checkedAttr = isDanger ? "" : "checked";
      return `
        <label class="scope-item ${isDanger ? "danger" : ""}">
          <input type="checkbox" name="scope" value="${escapeHtml(scope)}" ${checkedAttr} />
          <div>
            <div class="scope-title">${escapeHtml(info.label)}${isDanger ? " (High risk)" : ""}</div>
            <div class="scope-desc">${escapeHtml(info.detail)}</div>
          </div>
        </label>
      `;
    })
    .join("");

  const clientPayload = {
    client_id: params.clientId,
    redirect_uri: params.redirectUri,
    state: params.state ?? "",
    resource: params.resource,
    code_challenge: params.codeChallenge,
    code_challenge_method: "S256",
  };

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Authorize ${safeClientName} — Pocketwise</title>
  <style>${BASE_STYLES}</style>
  ${renderFirebaseScripts(params.firebaseConfig)}
</head>
<body>
  <div class="wrap">
    <div class="brand"><span class="brand-dot">P</span> Pocketwise</div>
    <div class="card">
      <div class="meta-pill">${escapeHtml(params.clientSource === "cimd" ? "Verified Metadata Client" : "Registered MCP Client")}</div>
      <h1>Authorize ${safeClientName}</h1>
      <p class="lead">
        This app wants to connect to your Pocketwise account and redirect back to <strong>${safeRedirectHost}</strong>.
        ${params.clientUri ? `<br><span class="muted">App website: ${escapeHtml(params.clientUri)}</span>` : ""}
      </p>

      <div id="status-box" class="notice hidden"></div>

      ${renderAuthBlock(params.firebaseConfig)}

      <div id="consent-section" class="hidden">
        <div class="scope-list">
          ${scopeHtml}
        </div>
        ${
          params.dangerRequested
            ? `<div class="notice error">This client requested <strong>reset_all_data</strong> access. Leave it unchecked unless you explicitly want this client to be able to wipe your data.</div>`
            : ""
        }
        <div class="btn-row">
          <button id="deny-btn" class="btn-secondary" type="button">Deny</button>
          <button id="allow-btn" class="btn-primary" type="button">Allow access</button>
        </div>
        <p class="muted" style="margin:12px 0 0;text-align:center;">
          You can revoke this connection anytime from Pocketwise &rarr; Account or <a href="/apps" style="color:var(--accent);">Connected Apps</a>.
        </p>
      </div>
    </div>
  </div>
  ${
    params.firebaseConfig
      ? `<script>
    (function() {
      const firebaseConfig = ${sanitizeJsonForScriptTag(params.firebaseConfig)};
      const oauthParams = ${sanitizeJsonForScriptTag(clientPayload)};
      firebase.initializeApp(firebaseConfig);
      const auth = firebase.auth();
      auth.setPersistence(firebase.auth.Auth.Persistence.NONE);

      let currentIdToken = null;
      const statusBox = document.getElementById("status-box");
      const authSection = document.getElementById("auth-section");
      const userBar = document.getElementById("user-bar");
      const userEmail = document.getElementById("user-email");
      const consentSection = document.getElementById("consent-section");

      function showStatus(msg, kind) {
        statusBox.textContent = msg;
        statusBox.className = "notice" + (kind ? " " + kind : "");
      }

      function clearStatus() {
        statusBox.className = "notice hidden";
        statusBox.textContent = "";
      }

      function setSignedIn(user, idToken) {
        currentIdToken = idToken;
        if (user) {
          authSection.classList.add("hidden");
          userBar.classList.remove("hidden");
          userEmail.textContent = user.email || "Signed in";
          consentSection.classList.remove("hidden");
        } else {
          authSection.classList.remove("hidden");
          userBar.classList.add("hidden");
          consentSection.classList.add("hidden");
        }
      }

      auth.onAuthStateChanged(async (user) => {
        if (!user) {
          setSignedIn(null, null);
          return;
        }
        try {
          const token = await user.getIdToken(true);
          setSignedIn(user, token);
        } catch (err) {
          showStatus("Could not verify your session. Please sign in again.", "error");
        }
      });

      document.getElementById("email-signin-btn").addEventListener("click", async () => {
        clearStatus();
        const email = document.getElementById("email-input").value.trim();
        const password = document.getElementById("password-input").value;
        if (!email || !password) {
          showStatus("Enter your email and password.", "error");
          return;
        }
        try {
          await auth.signInWithEmailAndPassword(email, password);
        } catch (err) {
          showStatus(err && err.message ? err.message : "Sign-in failed.", "error");
        }
      });

      document.getElementById("google-signin-btn").addEventListener("click", async () => {
        clearStatus();
        try {
          const provider = new firebase.auth.GoogleAuthProvider();
          await auth.signInWithPopup(provider);
        } catch (err) {
          showStatus(err && err.message ? err.message : "Google sign-in failed.", "error");
        }
      });

      document.getElementById("signout-btn").addEventListener("click", async () => {
        await auth.signOut();
        clearStatus();
      });

      async function submitDecision(decision) {
        if (!currentIdToken) {
          showStatus("Please sign in first.", "error");
          return;
        }
        const selectedScopes = Array.from(
          document.querySelectorAll('input[name="scope"]:checked')
        ).map((el) => el.value);

        if (decision === "allow" && selectedScopes.length === 0) {
          showStatus("Select at least one permission or click Deny.", "error");
          return;
        }

        const allowBtn = document.getElementById("allow-btn");
        const denyBtn = document.getElementById("deny-btn");
        allowBtn.disabled = true;
        denyBtn.disabled = true;
        clearStatus();

        try {
          const res = await fetch("/oauth/authorize", {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              "Authorization": "Bearer " + currentIdToken
            },
            body: JSON.stringify({
              ...oauthParams,
              decision,
              scopes: selectedScopes
            })
          });
          const data = await res.json();
          if (!res.ok) {
            showStatus(data.error_description || data.error || "Authorization failed.", "error");
            allowBtn.disabled = false;
            denyBtn.disabled = false;
            return;
          }
          if (typeof data.redirectUrl === "string") {
            const target = new URL(data.redirectUrl);
            const isLocal = target.hostname === "localhost" || target.hostname === "127.0.0.1" || target.hostname === "[::1]";
            if (target.protocol === "https:" || (target.protocol === "http:" && isLocal)) {
              window.location.replace(data.redirectUrl);
              return;
            }
          }
          showStatus("Authorization completed, but redirect URL was rejected.", "error");
        } catch (err) {
          showStatus("Network error while authorizing. Please try again.", "error");
          allowBtn.disabled = false;
          denyBtn.disabled = false;
        }
      }

      document.getElementById("allow-btn").addEventListener("click", () => submitDecision("allow"));
      document.getElementById("deny-btn").addEventListener("click", () => submitDecision("deny"));
    })();
  </script>`
      : ""
  }
</body>
</html>`;
}

export function renderConnectedAppsPortal(firebaseConfig: FirebaseWebConfig | null): string {
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Connected Apps & Tokens — Pocketwise</title>
  <style>${BASE_STYLES}</style>
  ${renderFirebaseScripts(firebaseConfig)}
</head>
<body>
  <div class="wrap wide">
    <div class="brand"><span class="brand-dot">P</span> Pocketwise</div>
    <div class="card">
      <h1>Connected Apps & Tokens</h1>
      <p class="lead">Manage AI assistants connected via OAuth and Personal Access Tokens (PATs). Revoking blocks access immediately.</p>
      <div id="status-box" class="notice hidden"></div>
      ${renderAuthBlock(firebaseConfig)}
    </div>

    <div id="portal-content" class="hidden">
      <div class="card">
        <h2>Connected OAuth Clients</h2>
        <div id="grants-list" class="muted">Loading...</div>
      </div>

      <div class="card">
        <h2>Personal Access Tokens</h2>
        <div id="pats-list" class="muted" style="margin-bottom:16px;">Loading...</div>
        <div style="border-top:1px solid var(--line);padding-top:16px;">
          <h2 style="margin-bottom:10px;">Create New Token</h2>
          <div class="field">
            <label class="field-label" for="pat-name">Token name</label>
            <input id="pat-name" type="text" maxlength="60" placeholder="e.g. Claude Desktop" />
          </div>
          <div class="field">
            <label class="field-label" for="pat-days">Expires after</label>
            <select id="pat-days">
              <option value="7">7 days</option>
              <option value="30" selected>30 days</option>
              <option value="90">90 days</option>
              <option value="365">365 days</option>
            </select>
          </div>
          <div class="scope-list">
            <label class="scope-item">
              <input type="checkbox" name="pat-scope" value="pocketwise:read" checked />
              <div>
                <div class="scope-title">Read your finances</div>
                <div class="scope-desc">Summary, transactions, goals, installments, categories.</div>
              </div>
            </label>
            <label class="scope-item">
              <input type="checkbox" name="pat-scope" value="pocketwise:write" checked />
              <div>
                <div class="scope-title">Update your finances</div>
                <div class="scope-desc">Add transactions, pay installments, delete single items, update profile.</div>
              </div>
            </label>
            <label class="scope-item danger">
              <input type="checkbox" name="pat-scope" value="pocketwise:danger" />
              <div>
                <div class="scope-title">Reset all account data (High risk)</div>
                <div class="scope-desc">Allows reset_all_data (still requires confirm=true).</div>
              </div>
            </label>
          </div>
          <button id="create-pat-btn" class="btn-primary" type="button">Create Token</button>
          <div id="new-token-wrap" class="hidden" style="margin-top:14px;">
            <div class="notice ok"><strong>Copy this token now.</strong> For your security, it will never be shown again.</div>
            <div id="new-token-value" class="token-box"></div>
            <button id="copy-token-btn" class="btn-secondary" type="button">Copy Token</button>
          </div>
        </div>
      </div>
    </div>
  </div>
  ${
    firebaseConfig
      ? `<script>
    (function() {
      const firebaseConfig = ${sanitizeJsonForScriptTag(firebaseConfig)};
      firebase.initializeApp(firebaseConfig);
      const auth = firebase.auth();
      auth.setPersistence(firebase.auth.Auth.Persistence.NONE);

      let currentIdToken = null;
      const statusBox = document.getElementById("status-box");
      const authSection = document.getElementById("auth-section");
      const userBar = document.getElementById("user-bar");
      const userEmail = document.getElementById("user-email");
      const portalContent = document.getElementById("portal-content");
      const grantsList = document.getElementById("grants-list");
      const patsList = document.getElementById("pats-list");

      function showStatus(msg, kind) {
        statusBox.textContent = msg;
        statusBox.className = "notice" + (kind ? " " + kind : "");
      }

      function clearStatus() {
        statusBox.className = "notice hidden";
        statusBox.textContent = "";
      }

      function el(tag, attrs, text) {
        const node = document.createElement(tag);
        if (attrs) {
          for (const [k, v] of Object.entries(attrs)) {
            if (k === "class") node.className = v;
            else node.setAttribute(k, v);
          }
        }
        if (text !== undefined) node.textContent = text;
        return node;
      }

      function fmtDate(ms) {
        if (!ms) return "—";
        try { return new Date(ms).toLocaleDateString(); } catch { return "—"; }
      }

      async function apiFetch(method, body) {
        const res = await fetch("/api/apps", {
          method,
          headers: {
            "Authorization": "Bearer " + currentIdToken,
            "Content-Type": "application/json"
          },
          body: body ? JSON.stringify(body) : undefined
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || "Request failed.");
        return data;
      }

      function renderScopeChips(scopes) {
        const wrap = el("div");
        for (const s of scopes || []) {
          wrap.appendChild(el("span", { class: s === "pocketwise:danger" ? "chip danger" : "chip" }, s));
        }
        return wrap;
      }

      async function refreshPortal() {
        try {
          const data = await apiFetch("GET");
          grantsList.textContent = "";
          if (!data.grants || data.grants.length === 0) {
            grantsList.appendChild(el("p", { class: "muted" }, "No OAuth apps connected yet."));
          } else {
            for (const g of data.grants) {
              const row = el("div", { class: "item-row" });
              const info = el("div");
              info.appendChild(el("div", { class: "item-name" }, g.clientName || g.clientId));
              info.appendChild(el("div", { class: "item-meta" }, "Connected " + fmtDate(g.createdAtMillis) + " • Last used " + fmtDate(g.lastUsedAtMillis)));
              info.appendChild(renderScopeChips(g.scopes));
              const btn = el("button", { class: "btn-danger", type: "button" }, "Revoke");
              btn.addEventListener("click", async () => {
                btn.disabled = true;
                try {
                  await apiFetch("POST", { action: "revoke_grant", grantId: g.grantId });
                  showStatus("OAuth access revoked immediately.", "ok");
                  await refreshPortal();
                } catch (err) {
                  showStatus(err.message, "error");
                  btn.disabled = false;
                }
              });
              row.appendChild(info);
              row.appendChild(btn);
              grantsList.appendChild(row);
            }
          }

          patsList.textContent = "";
          if (!data.tokens || data.tokens.length === 0) {
            patsList.appendChild(el("p", { class: "muted" }, "No personal access tokens yet."));
          } else {
            for (const t of data.tokens) {
              const row = el("div", { class: "item-row" });
              const info = el("div");
              const status = t.revoked ? "Revoked" : (t.expiresAtMillis < Date.now() ? "Expired" : "Active");
              info.appendChild(el("div", { class: "item-name" }, t.name + " (" + status + ")"));
              info.appendChild(el("div", { class: "item-meta" }, t.prefix + " • Expires " + fmtDate(t.expiresAtMillis)));
              info.appendChild(renderScopeChips(t.scopes));
              row.appendChild(info);
              if (!t.revoked) {
                const btn = el("button", { class: "btn-danger", type: "button" }, "Revoke");
                btn.addEventListener("click", async () => {
                  btn.disabled = true;
                  try {
                    await apiFetch("POST", { action: "revoke_pat", tokenId: t.tokenId });
                    showStatus("Token revoked immediately.", "ok");
                    await refreshPortal();
                  } catch (err) {
                    showStatus(err.message, "error");
                    btn.disabled = false;
                  }
                });
                row.appendChild(btn);
              }
              patsList.appendChild(row);
            }
          }
        } catch (err) {
          showStatus(err.message, "error");
        }
      }

      auth.onAuthStateChanged(async (user) => {
        if (!user) {
          currentIdToken = null;
          authSection.classList.remove("hidden");
          userBar.classList.add("hidden");
          portalContent.classList.add("hidden");
          return;
        }
        currentIdToken = await user.getIdToken(true);
        authSection.classList.add("hidden");
        userBar.classList.remove("hidden");
        userEmail.textContent = user.email || "Signed in";
        portalContent.classList.remove("hidden");
        await refreshPortal();
      });

      document.getElementById("email-signin-btn").addEventListener("click", async () => {
        clearStatus();
        try {
          await auth.signInWithEmailAndPassword(
            document.getElementById("email-input").value.trim(),
            document.getElementById("password-input").value
          );
        } catch (err) {
          showStatus(err && err.message ? err.message : "Sign-in failed.", "error");
        }
      });

      document.getElementById("google-signin-btn").addEventListener("click", async () => {
        clearStatus();
        try {
          await auth.signInWithPopup(new firebase.auth.GoogleAuthProvider());
        } catch (err) {
          showStatus(err && err.message ? err.message : "Google sign-in failed.", "error");
        }
      });

      document.getElementById("signout-btn").addEventListener("click", async () => {
        await auth.signOut();
        document.getElementById("new-token-wrap").classList.add("hidden");
        document.getElementById("new-token-value").textContent = "";
      });

      document.getElementById("create-pat-btn").addEventListener("click", async () => {
        clearStatus();
        const name = document.getElementById("pat-name").value.trim();
        const expiresInDays = Number.parseInt(document.getElementById("pat-days").value, 10) || 30;
        const scopes = Array.from(document.querySelectorAll('input[name="pat-scope"]:checked')).map((i) => i.value);
        if (!name) {
          showStatus("Enter a token name.", "error");
          return;
        }
        if (scopes.length === 0) {
          showStatus("Select at least one scope.", "error");
          return;
        }
        const btn = document.getElementById("create-pat-btn");
        btn.disabled = true;
        try {
          const data = await apiFetch("POST", { action: "create_pat", name, scopes, expiresInDays });
          document.getElementById("new-token-value").textContent = data.plaintextToken;
          document.getElementById("new-token-wrap").classList.remove("hidden");
          document.getElementById("pat-name").value = "";
          showStatus("Token created. Copy it now — it will not be shown again.", "ok");
          await refreshPortal();
        } catch (err) {
          showStatus(err.message, "error");
        } finally {
          btn.disabled = false;
        }
      });

      document.getElementById("copy-token-btn").addEventListener("click", async () => {
        const val = document.getElementById("new-token-value").textContent;
        if (!val) return;
        try {
          await navigator.clipboard.writeText(val);
          showStatus("Copied token to clipboard.", "ok");
        } catch {
          showStatus("Select and copy the token manually.", "error");
        }
      });
    })();
  </script>`
      : ""
  }
</body>
</html>`;
}
