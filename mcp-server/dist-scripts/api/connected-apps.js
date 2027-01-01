import { z } from "zod";
import { checkRateLimit, createPersonalAccessToken, listUserOAuthGrants, listUserPersonalAccessTokens, revokeOAuthGrant, revokePersonalAccessToken, } from "../lib/auth-store.js";
import { getFirebaseWebConfig, getPocketwiseAuth } from "../lib/firebase.js";
import { extractBearerToken, firstHeaderValue, getQueryParam, parseJsonBody, sendHtml, sendJson, } from "../lib/http.js";
import { parseScopes } from "../lib/oauth-config.js";
import { renderConnectedAppsPortal } from "../lib/web-pages.js";
const postActionSchema = z.discriminatedUnion("action", [
    z.object({
        action: z.literal("create_pat"),
        name: z.string().trim().min(1).max(60),
        scopes: z.array(z.string()).min(1).max(5),
        expiresInDays: z.number().int().min(1).max(365).default(30),
    }),
    z.object({
        action: z.literal("revoke_grant"),
        grantId: z.string().regex(/^[A-Za-z0-9_-]{8,80}$/),
    }),
    z.object({
        action: z.literal("revoke_pat"),
        tokenId: z.string().regex(/^[A-Za-z0-9]{12}$/),
    }),
]);
export default async function handler(req, res) {
    // Serve the Connected Apps & PAT web portal HTML when requested at /apps
    const view = getQueryParam(req, "view");
    const accept = (firstHeaderValue(req.headers.accept) ?? "").toLowerCase();
    const isPortalRequest = req.method === "GET" && (view === "portal" || (accept.includes("text/html") && !extractBearerToken(req)));
    if (isPortalRequest) {
        sendHtml(res, 200, renderConnectedAppsPortal(getFirebaseWebConfig()));
        return;
    }
    // All API calls require a verified, non-revoked Firebase ID token (no wildcard CORS)
    const idToken = extractBearerToken(req);
    if (!idToken) {
        sendJson(res, 401, { error: "Missing Firebase ID token." });
        return;
    }
    let uid;
    try {
        const decoded = await getPocketwiseAuth().verifyIdToken(idToken, true);
        uid = decoded.uid;
    }
    catch {
        sendJson(res, 401, { error: "Invalid or expired sign-in session." });
        return;
    }
    try {
        const rl = await checkRateLimit({
            bucketKey: `apps_api:${uid}`,
            limit: 60,
            windowMs: 60 * 1000,
        });
        if (!rl.allowed) {
            sendJson(res, 429, { error: "Too many requests. Please wait a minute." });
            return;
        }
    }
    catch {
        sendJson(res, 500, { error: "Service unavailable." });
        return;
    }
    if (req.method === "GET") {
        try {
            const [grants, tokens] = await Promise.all([
                listUserOAuthGrants(uid),
                listUserPersonalAccessTokens(uid),
            ]);
            sendJson(res, 200, {
                grants: grants.map((g) => ({
                    grantId: g.grantId,
                    clientId: g.clientId,
                    clientName: g.clientName,
                    scopes: g.scopes,
                    createdAtMillis: g.createdAtMillis,
                    lastUsedAtMillis: g.lastUsedAtMillis,
                    expiresAtMillis: g.expiresAtMillis,
                })),
                tokens,
            });
        }
        catch {
            sendJson(res, 500, { error: "Failed to load connected apps." });
        }
        return;
    }
    if (req.method === "POST") {
        let rawBody;
        try {
            rawBody = await parseJsonBody(req, 16 * 1024);
        }
        catch {
            sendJson(res, 400, { error: "Invalid JSON payload." });
            return;
        }
        const parsed = postActionSchema.safeParse(rawBody);
        if (!parsed.success) {
            sendJson(res, 400, { error: "Invalid request action or parameters." });
            return;
        }
        const payload = parsed.data;
        try {
            if (payload.action === "create_pat") {
                const scopes = parseScopes(payload.scopes);
                if (scopes.length === 0) {
                    sendJson(res, 400, { error: "Select at least one valid scope." });
                    return;
                }
                const created = await createPersonalAccessToken({
                    uid,
                    name: payload.name,
                    scopes,
                    expiresInDays: payload.expiresInDays,
                });
                sendJson(res, 201, {
                    token: {
                        tokenId: created.token.tokenId,
                        name: created.token.name,
                        prefix: created.token.prefix,
                        scopes: created.token.scopes,
                        createdAtMillis: created.token.createdAtMillis,
                        expiresAtMillis: created.token.expiresAtMillis,
                        revoked: false,
                    },
                    plaintextToken: created.plaintextToken,
                });
                return;
            }
            if (payload.action === "revoke_grant") {
                const ok = await revokeOAuthGrant(uid, payload.grantId);
                if (!ok) {
                    sendJson(res, 404, { error: "Connected app not found." });
                    return;
                }
                sendJson(res, 200, { revoked: true });
                return;
            }
            if (payload.action === "revoke_pat") {
                const ok = await revokePersonalAccessToken(uid, payload.tokenId);
                if (!ok) {
                    sendJson(res, 404, { error: "Token not found." });
                    return;
                }
                sendJson(res, 200, { revoked: true });
                return;
            }
        }
        catch {
            sendJson(res, 500, { error: "Action failed. Please try again." });
            return;
        }
    }
    res.setHeader("Allow", "GET, POST");
    sendJson(res, 405, { error: "Method not allowed." });
}
