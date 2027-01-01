import { checkRateLimit, consumeAuthorizationCode, createOAuthGrantAndRefreshToken, getOAuthClient, rotateRefreshToken, } from "../lib/auth-store.js";
import { extractClientBasicOrBodyCredentials, getClientIpHash, getMcpResourceUrl, getPublicBaseUrl, parseRequestParams, sendJson, } from "../lib/http.js";
import { normalizeResourceUrl, safeEqual, sha256Hex, verifyPkceS256, } from "../lib/oauth-config.js";
import { signAccessToken } from "../lib/tokens.js";
function verifyClientAuth(client, clientSecret) {
    if (client.tokenEndpointAuthMethod === "none") {
        return true;
    }
    if (!clientSecret || !client.clientSecretHash)
        return false;
    return safeEqual(sha256Hex(clientSecret), client.clientSecretHash);
}
export default async function handler(req, res) {
    if (req.method !== "POST") {
        res.setHeader("Allow", "POST");
        sendJson(res, 405, { error: "invalid_request", error_description: "Use POST for the token endpoint." });
        return;
    }
    try {
        const ipHash = getClientIpHash(req);
        const rl = await checkRateLimit({
            bucketKey: `token:${ipHash}`,
            limit: 60,
            windowMs: 60 * 1000,
        });
        if (!rl.allowed) {
            res.setHeader("Retry-After", String(Math.max(1, Math.ceil((rl.resetAtMillis - Date.now()) / 1000))));
            sendJson(res, 429, { error: "temporarily_unavailable", error_description: "Rate limit exceeded." });
            return;
        }
    }
    catch {
        sendJson(res, 500, { error: "server_error", error_description: "Token endpoint unavailable." });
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
    const grantType = params.grant_type ?? "";
    const creds = extractClientBasicOrBodyCredentials(req, params);
    const clientId = creds.clientId?.trim() ?? "";
    if (!clientId) {
        sendJson(res, 401, { error: "invalid_client", error_description: "Missing client_id." });
        return;
    }
    const client = await getOAuthClient(clientId);
    if (!client || !verifyClientAuth(client, creds.clientSecret)) {
        sendJson(res, 401, { error: "invalid_client", error_description: "Invalid client credentials." });
        return;
    }
    const issuer = getPublicBaseUrl(req).replace(/\/+$/, "");
    const expectedResource = normalizeResourceUrl(getMcpResourceUrl(req));
    if (!expectedResource) {
        sendJson(res, 500, { error: "server_error", error_description: "Invalid server resource configuration." });
        return;
    }
    if (grantType === "authorization_code") {
        const code = params.code?.trim() ?? "";
        const redirectUri = params.redirect_uri?.trim() ?? "";
        const codeVerifier = params.code_verifier?.trim() ?? "";
        const rawResource = params.resource?.trim();
        if (!code || !redirectUri || !codeVerifier) {
            sendJson(res, 400, {
                error: "invalid_request",
                error_description: "code, redirect_uri, and code_verifier are required.",
            });
            return;
        }
        const normalizedResource = rawResource ? normalizeResourceUrl(rawResource) : expectedResource;
        if (!normalizedResource || normalizedResource !== expectedResource) {
            sendJson(res, 400, {
                error: "invalid_target",
                error_description: "Resource parameter does not match this MCP server.",
            });
            return;
        }
        const consumed = await consumeAuthorizationCode(code);
        if (!consumed) {
            sendJson(res, 400, {
                error: "invalid_grant",
                error_description: "Authorization code is invalid, expired, or already used.",
            });
            return;
        }
        if (consumed.clientId !== client.clientId) {
            sendJson(res, 400, { error: "invalid_grant", error_description: "Authorization code client mismatch." });
            return;
        }
        if (consumed.redirectUri !== redirectUri) {
            sendJson(res, 400, { error: "invalid_grant", error_description: "redirect_uri mismatch." });
            return;
        }
        if (consumed.resource !== normalizedResource) {
            sendJson(res, 400, { error: "invalid_target", error_description: "Resource mismatch for authorization code." });
            return;
        }
        if (!verifyPkceS256(codeVerifier, consumed.codeChallenge)) {
            sendJson(res, 400, { error: "invalid_grant", error_description: "PKCE code_verifier validation failed." });
            return;
        }
        try {
            const grant = await createOAuthGrantAndRefreshToken({
                uid: consumed.uid,
                clientId: consumed.clientId,
                clientName: consumed.clientName,
                scopes: consumed.scopes,
                resource: consumed.resource,
            });
            const signed = await signAccessToken({
                uid: consumed.uid,
                grantId: grant.grantId,
                clientId: consumed.clientId,
                clientName: consumed.clientName,
                scopes: consumed.scopes,
                issuer,
                resource: consumed.resource,
            });
            sendJson(res, 200, {
                access_token: signed.accessToken,
                token_type: "Bearer",
                expires_in: signed.expiresIn,
                refresh_token: grant.refreshToken,
                scope: consumed.scopes.join(" "),
                resource: consumed.resource,
            });
        }
        catch {
            sendJson(res, 500, { error: "server_error", error_description: "Failed to mint tokens." });
        }
        return;
    }
    if (grantType === "refresh_token") {
        const rawRefresh = params.refresh_token?.trim() ?? "";
        const rawResource = params.resource?.trim();
        if (!rawRefresh) {
            sendJson(res, 400, { error: "invalid_request", error_description: "refresh_token is required." });
            return;
        }
        const normalizedResource = rawResource ? normalizeResourceUrl(rawResource) : expectedResource;
        if (!normalizedResource || normalizedResource !== expectedResource) {
            sendJson(res, 400, { error: "invalid_target", error_description: "Invalid resource parameter." });
            return;
        }
        const rotated = await rotateRefreshToken({
            rawRefreshToken: rawRefresh,
            clientId: client.clientId,
            resource: normalizedResource,
        });
        if (!rotated.ok) {
            sendJson(res, 400, { error: "invalid_grant", error_description: rotated.error });
            return;
        }
        try {
            const signed = await signAccessToken({
                uid: rotated.uid,
                grantId: rotated.grantId,
                clientId: rotated.clientId,
                clientName: rotated.clientName,
                scopes: rotated.scopes,
                issuer,
                resource: rotated.resource,
            });
            sendJson(res, 200, {
                access_token: signed.accessToken,
                token_type: "Bearer",
                expires_in: signed.expiresIn,
                refresh_token: rotated.refreshToken,
                scope: rotated.scopes.join(" "),
                resource: rotated.resource,
            });
        }
        catch {
            sendJson(res, 500, { error: "server_error", error_description: "Failed to rotate tokens." });
        }
        return;
    }
    sendJson(res, 400, {
        error: "unsupported_grant_type",
        error_description: "Only authorization_code and refresh_token grant types are supported.",
    });
}
