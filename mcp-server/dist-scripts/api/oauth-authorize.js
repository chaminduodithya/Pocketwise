import { z } from "zod";
import { checkRateLimit, createAuthorizationCode, getOAuthClient, } from "../lib/auth-store.js";
import { getFirebaseWebConfig, getPocketwiseAuth } from "../lib/firebase.js";
import { extractBearerToken, getClientIpHash, getMcpResourceUrl, getQueryParam, parseJsonBody, sendHtml, sendJson, } from "../lib/http.js";
import { isExactRedirectUriMatch, normalizeResourceUrl, normalizeScopesForDefaultConsent, parseScopes, validateRedirectUri, } from "../lib/oauth-config.js";
import { renderConsentPage, renderErrorPage } from "../lib/web-pages.js";
const decisionSchema = z.object({
    client_id: z.string().min(1).max(512),
    redirect_uri: z.string().min(1).max(2048),
    state: z.string().max(1024).optional(),
    resource: z.string().max(512).optional(),
    code_challenge: z.string().regex(/^[A-Za-z0-9\-_]{43,128}$/),
    code_challenge_method: z.literal("S256"),
    decision: z.enum(["allow", "deny"]),
    scopes: z.array(z.string()).max(10).optional(),
});
function buildRedirectUrl(baseUri, params) {
    const url = new URL(baseUri);
    for (const [k, v] of Object.entries(params)) {
        url.searchParams.set(k, v);
    }
    return url.toString();
}
export default async function handler(req, res) {
    if (req.method === "GET") {
        const clientId = getQueryParam(req, "client_id") ?? "";
        const redirectUri = getQueryParam(req, "redirect_uri") ?? "";
        const responseType = getQueryParam(req, "response_type") ?? "";
        const codeChallenge = getQueryParam(req, "code_challenge") ?? "";
        const codeChallengeMethod = getQueryParam(req, "code_challenge_method") ?? "";
        const state = getQueryParam(req, "state") ?? "";
        const rawScope = getQueryParam(req, "scope");
        const rawResource = getQueryParam(req, "resource");
        if (!clientId || !redirectUri) {
            sendHtml(res, 400, renderErrorPage("Invalid request", "Missing client_id or redirect_uri."));
            return;
        }
        const client = await getOAuthClient(clientId);
        if (!client) {
            sendHtml(res, 400, renderErrorPage("Unknown client", "This OAuth client is not registered or its registration expired."));
            return;
        }
        const redirectCheck = validateRedirectUri(redirectUri);
        if (!redirectCheck.ok || !isExactRedirectUriMatch(redirectUri, client.redirectUris)) {
            sendHtml(res, 400, renderErrorPage("Invalid redirect URI", "The redirect_uri does not exactly match the registered client."));
            return;
        }
        if (responseType !== "code") {
            sendHtml(res, 400, renderErrorPage("Unsupported response type", "Only response_type=code is supported."));
            return;
        }
        if (codeChallengeMethod !== "S256" || !/^[A-Za-z0-9\-_]{43,128}$/.test(codeChallenge)) {
            sendHtml(res, 400, renderErrorPage("PKCE required", "OAuth 2.1 requires code_challenge_method=S256 and a valid code_challenge."));
            return;
        }
        const expectedResource = normalizeResourceUrl(getMcpResourceUrl(req));
        const requestedResource = rawResource ? normalizeResourceUrl(rawResource) : expectedResource;
        if (!expectedResource || !requestedResource || requestedResource !== expectedResource) {
            sendHtml(res, 400, renderErrorPage("Invalid resource", "The requested resource parameter does not match this MCP server URL."));
            return;
        }
        const scopeInfo = normalizeScopesForDefaultConsent(rawScope);
        if (scopeInfo.invalid.length > 0) {
            sendHtml(res, 400, renderErrorPage("Invalid scope", "One or more requested permissions are not supported by Pocketwise."));
            return;
        }
        const requestedScopes = scopeInfo.valid.length > 0 ? scopeInfo.valid : ["pocketwise:read", "pocketwise:write"];
        sendHtml(res, 200, renderConsentPage({
            clientId: client.clientId,
            clientName: client.clientName,
            clientSource: client.source,
            ...(client.clientUri ? { clientUri: client.clientUri } : {}),
            redirectUri: redirectCheck.normalized,
            state,
            resource: expectedResource,
            codeChallenge,
            requestedScopes: requestedScopes,
            dangerRequested: scopeInfo.dangerRequested,
            firebaseConfig: getFirebaseWebConfig(),
        }));
        return;
    }
    if (req.method === "POST") {
        try {
            const ipHash = getClientIpHash(req);
            const rl = await checkRateLimit({
                bucketKey: `authorize:${ipHash}`,
                limit: 30,
                windowMs: 60 * 1000,
            });
            if (!rl.allowed) {
                sendJson(res, 429, {
                    error: "temporarily_unavailable",
                    error_description: "Too many authorization attempts. Please wait a minute.",
                });
                return;
            }
        }
        catch {
            sendJson(res, 500, { error: "server_error", error_description: "Authorization unavailable." });
            return;
        }
        const idToken = extractBearerToken(req);
        if (!idToken) {
            sendJson(res, 401, {
                error: "access_denied",
                error_description: "Sign in with your Pocketwise account to approve access.",
            });
            return;
        }
        let uid;
        try {
            const decoded = await getPocketwiseAuth().verifyIdToken(idToken, true);
            uid = decoded.uid;
        }
        catch {
            sendJson(res, 401, {
                error: "access_denied",
                error_description: "Your sign-in session is invalid or expired. Please sign in again.",
            });
            return;
        }
        let rawBody;
        try {
            rawBody = await parseJsonBody(req, 16 * 1024);
        }
        catch {
            sendJson(res, 400, { error: "invalid_request", error_description: "Invalid JSON body." });
            return;
        }
        const parsed = decisionSchema.safeParse(rawBody);
        if (!parsed.success) {
            sendJson(res, 400, { error: "invalid_request", error_description: "Invalid authorization parameters." });
            return;
        }
        const data = parsed.data;
        const client = await getOAuthClient(data.client_id);
        if (!client) {
            sendJson(res, 400, { error: "invalid_client", error_description: "Unknown or expired client." });
            return;
        }
        const redirectCheck = validateRedirectUri(data.redirect_uri);
        if (!redirectCheck.ok || !isExactRedirectUriMatch(data.redirect_uri, client.redirectUris)) {
            sendJson(res, 400, { error: "invalid_request", error_description: "Redirect URI mismatch." });
            return;
        }
        const expectedResource = normalizeResourceUrl(getMcpResourceUrl(req));
        const requestedResource = data.resource ? normalizeResourceUrl(data.resource) : expectedResource;
        if (!expectedResource || !requestedResource || requestedResource !== expectedResource) {
            sendJson(res, 400, { error: "invalid_target", error_description: "Invalid RFC 8707 resource parameter." });
            return;
        }
        if (data.decision === "deny") {
            const redirectParams = {
                error: "access_denied",
                error_description: "The user denied the authorization request.",
            };
            if (data.state)
                redirectParams.state = data.state;
            sendJson(res, 200, {
                redirectUrl: buildRedirectUrl(redirectCheck.normalized, redirectParams),
            });
            return;
        }
        const approvedScopes = parseScopes(data.scopes);
        if (approvedScopes.length === 0) {
            sendJson(res, 400, { error: "invalid_scope", error_description: "Select at least one valid scope." });
            return;
        }
        try {
            const code = await createAuthorizationCode({
                clientId: client.clientId,
                clientName: client.clientName,
                redirectUri: redirectCheck.normalized,
                uid,
                scopes: approvedScopes,
                resource: expectedResource,
                codeChallenge: data.code_challenge,
            });
            const redirectParams = { code };
            if (data.state)
                redirectParams.state = data.state;
            sendJson(res, 200, {
                redirectUrl: buildRedirectUrl(redirectCheck.normalized, redirectParams),
            });
        }
        catch {
            sendJson(res, 500, { error: "server_error", error_description: "Failed to issue authorization code." });
        }
        return;
    }
    res.setHeader("Allow", "GET, POST");
    sendJson(res, 405, { error: "invalid_request", error_description: "Method not allowed." });
}
