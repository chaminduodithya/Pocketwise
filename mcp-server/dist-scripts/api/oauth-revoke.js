import { jwtVerify } from "jose";
import { revokeByRefreshToken, revokeOAuthGrant, revokePersonalAccessTokenByRaw, } from "../lib/auth-store.js";
import { getConfig } from "../lib/firebase.js";
import { extractClientBasicOrBodyCredentials, parseRequestParams, sendJson, } from "../lib/http.js";
export default async function handler(req, res) {
    if (req.method !== "POST") {
        res.setHeader("Allow", "POST");
        sendJson(res, 405, { error: "invalid_request", error_description: "Use POST for token revocation." });
        return;
    }
    let params;
    try {
        params = await parseRequestParams(req);
    }
    catch {
        sendJson(res, 400, { error: "invalid_request", error_description: "Invalid request payload." });
        return;
    }
    const token = params.token?.trim() ?? "";
    const creds = extractClientBasicOrBodyCredentials(req, params);
    // Per RFC 7009 Section 2.2, return 200 OK even for unknown/already-revoked tokens
    if (!token) {
        sendJson(res, 200, { revoked: true });
        return;
    }
    try {
        if (token.startsWith("pw_rt_")) {
            await revokeByRefreshToken(token, creds.clientId);
        }
        else if (token.startsWith("pw_pat_")) {
            await revokePersonalAccessTokenByRaw(token);
        }
        else {
            const secret = getConfig().oauthJwtSecret;
            if (secret && secret.length >= 32) {
                try {
                    const { payload } = await jwtVerify(token, new TextEncoder().encode(secret), {
                        algorithms: ["HS256"],
                    });
                    const uid = typeof payload.sub === "string" ? payload.sub : "";
                    const grantId = typeof payload.jti === "string" ? payload.jti : "";
                    if (uid && grantId) {
                        await revokeOAuthGrant(uid, grantId);
                    }
                }
                catch {
                    // Invalid or expired JWT — still respond 200 per RFC 7009
                }
            }
        }
    }
    catch {
        // Still return 200 to avoid leaking token state
    }
    sendJson(res, 200, { revoked: true });
}
