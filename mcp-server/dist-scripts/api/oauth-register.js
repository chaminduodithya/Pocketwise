import { z } from "zod";
import { checkRateLimit, registerOAuthClient } from "../lib/auth-store.js";
import { getClientIpHash, parseJsonBody, sendJson, } from "../lib/http.js";
import { ALL_SCOPES, isPrivateOrBlockedHost, parseScopes, validateRedirectUri, } from "../lib/oauth-config.js";
const dcrSchema = z.object({
    client_name: z.string().trim().min(1).max(80).optional(),
    redirect_uris: z.array(z.string().min(1).max(2048)).min(1).max(10),
    token_endpoint_auth_method: z
        .enum(["none", "client_secret_post", "client_secret_basic"])
        .optional(),
    grant_types: z.array(z.string()).max(5).optional(),
    response_types: z.array(z.string()).max(5).optional(),
    scope: z.string().max(200).optional(),
    client_uri: z.string().max(512).optional(),
    logo_uri: z.string().max(512).optional(),
});
export default async function handler(req, res) {
    if (req.method !== "POST") {
        res.setHeader("Allow", "POST");
        sendJson(res, 405, { error: "invalid_request", error_description: "Use POST for client registration." });
        return;
    }
    // Rate limit DCR per IP hash to prevent client registry flooding
    try {
        const ipHash = getClientIpHash(req);
        const rl = await checkRateLimit({
            bucketKey: `dcr:${ipHash}`,
            limit: 20,
            windowMs: 60 * 60 * 1000, // 20 registrations / hour / IP
        });
        if (!rl.allowed) {
            res.setHeader("Retry-After", String(Math.max(1, Math.ceil((rl.resetAtMillis - Date.now()) / 1000))));
            sendJson(res, 429, {
                error: "invalid_request",
                error_description: "Too many client registrations. Please try again later.",
            });
            return;
        }
    }
    catch {
        sendJson(res, 500, { error: "server_error", error_description: "Registration unavailable." });
        return;
    }
    let body;
    try {
        body = await parseJsonBody(req, 16 * 1024);
    }
    catch {
        sendJson(res, 400, { error: "invalid_client_metadata", error_description: "Invalid JSON body." });
        return;
    }
    const parsed = dcrSchema.safeParse(body);
    if (!parsed.success) {
        sendJson(res, 400, {
            error: "invalid_client_metadata",
            error_description: "Invalid client registration metadata.",
        });
        return;
    }
    const data = parsed.data;
    const validatedRedirectUris = [];
    for (const rawUri of data.redirect_uris) {
        const check = validateRedirectUri(rawUri);
        if (!check.ok) {
            sendJson(res, 400, { error: "invalid_redirect_uri", error_description: check.error });
            return;
        }
        if (!validatedRedirectUris.includes(check.normalized)) {
            validatedRedirectUris.push(check.normalized);
        }
    }
    if (data.grant_types && data.grant_types.some((g) => g !== "authorization_code" && g !== "refresh_token")) {
        sendJson(res, 400, {
            error: "invalid_client_metadata",
            error_description: "Unsupported grant_type. Only authorization_code and refresh_token are supported.",
        });
        return;
    }
    if (data.response_types && data.response_types.some((r) => r !== "code")) {
        sendJson(res, 400, {
            error: "invalid_client_metadata",
            error_description: "Unsupported response_type. Only code is supported.",
        });
        return;
    }
    let safeClientUri;
    if (data.client_uri) {
        try {
            const u = new URL(data.client_uri);
            if (u.protocol === "https:" && !isPrivateOrBlockedHost(u.hostname)) {
                safeClientUri = u.toString();
            }
        }
        catch {
            sendJson(res, 400, { error: "invalid_client_metadata", error_description: "client_uri must be a valid https URL." });
            return;
        }
    }
    const requestedScopes = parseScopes(data.scope);
    const scopeString = requestedScopes.length > 0
        ? requestedScopes.join(" ")
        : ALL_SCOPES.filter((s) => s !== "pocketwise:danger").join(" ");
    try {
        const { client, plainClientSecret } = await registerOAuthClient({
            clientName: data.client_name ?? "MCP Client",
            redirectUris: validatedRedirectUris,
            tokenEndpointAuthMethod: data.token_endpoint_auth_method ?? "none",
            scope: scopeString,
            ...(safeClientUri ? { clientUri: safeClientUri } : {}),
        });
        sendJson(res, 201, {
            client_id: client.clientId,
            ...(plainClientSecret ? { client_secret: plainClientSecret, client_secret_expires_at: Math.floor(client.expiresAtMillis / 1000) } : {}),
            client_id_issued_at: Math.floor(client.createdAtMillis / 1000),
            client_name: client.clientName,
            redirect_uris: client.redirectUris,
            grant_types: client.grantTypes,
            response_types: client.responseTypes,
            token_endpoint_auth_method: client.tokenEndpointAuthMethod,
            scope: client.scope,
            ...(client.clientUri ? { client_uri: client.clientUri } : {}),
        });
    }
    catch {
        sendJson(res, 500, { error: "server_error", error_description: "Failed to register client." });
    }
}
