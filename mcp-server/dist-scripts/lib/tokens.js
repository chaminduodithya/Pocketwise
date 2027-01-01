import { SignJWT, jwtVerify } from "jose";
import { getActiveOAuthGrant, verifyPersonalAccessToken, } from "./auth-store.js";
import { getConfig } from "./firebase.js";
import { extractBearerToken, getMcpResourceUrl, getPublicBaseUrl } from "./http.js";
import { ACCESS_TOKEN_TTL_SECONDS, ALL_SCOPES, normalizeResourceUrl, parseScopes, safeEqual, } from "./oauth-config.js";
function getSigningSecretBytes() {
    const secret = getConfig().oauthJwtSecret;
    if (!secret || secret.length < 32) {
        throw new Error("Missing or too-short env var: OAUTH_JWT_SECRET (minimum 32 characters).");
    }
    return new TextEncoder().encode(secret);
}
export async function signAccessToken(input) {
    const secretBytes = getSigningSecretBytes();
    const normalizedResource = normalizeResourceUrl(input.resource);
    if (!normalizedResource) {
        throw new Error("Invalid OAuth resource URL.");
    }
    const accessToken = await new SignJWT({
        scope: input.scopes.join(" "),
        cid: input.clientId,
        cn: input.clientName.slice(0, 80),
    })
        .setProtectedHeader({ alg: "HS256", typ: "at+jwt" })
        .setIssuer(input.issuer.replace(/\/+$/, ""))
        .setAudience(normalizedResource)
        .setSubject(input.uid)
        .setJti(input.grantId)
        .setIssuedAt()
        .setExpirationTime(`${ACCESS_TOKEN_TTL_SECONDS}s`)
        .sign(secretBytes);
    return { accessToken, expiresIn: ACCESS_TOKEN_TTL_SECONDS };
}
export async function authenticateMcpRequest(req) {
    const rawToken = extractBearerToken(req);
    if (!rawToken) {
        return {
            ok: false,
            failure: {
                status: 401,
                error: "invalid_token",
                message: "Authentication required. Provide a valid Bearer OAuth access token or PAT.",
            },
        };
    }
    // 1) Personal Access Token (pw_pat_...)
    if (rawToken.startsWith("pw_pat_")) {
        const pat = await verifyPersonalAccessToken(rawToken);
        if (!pat) {
            return {
                ok: false,
                failure: {
                    status: 401,
                    error: "invalid_token",
                    message: "Personal access token is invalid, expired, or revoked.",
                },
            };
        }
        return {
            ok: true,
            context: {
                uid: pat.uid,
                scopes: pat.scopes,
                authType: "pat",
                actorId: pat.tokenId,
                clientName: pat.name,
            },
        };
    }
    // 2) Legacy shared MCP_API_TOKEN (kept during Phase 4 transition; do NOT remove yet)
    const config = getConfig();
    if (config.apiToken && config.allowedUserUid && safeEqual(rawToken, config.apiToken)) {
        return {
            ok: true,
            context: {
                uid: config.allowedUserUid,
                scopes: [...ALL_SCOPES],
                authType: "legacy_shared_token",
                actorId: "legacy_mcp_api_token",
                clientName: "Legacy MCP_API_TOKEN",
            },
        };
    }
    // 3) OAuth 2.1 JWT access token (signed via jose, bound to issuer + RFC 8707 resource audience + live grant check)
    if (!config.oauthJwtSecret || config.oauthJwtSecret.length < 32) {
        return {
            ok: false,
            failure: {
                status: 401,
                error: "invalid_token",
                message: "Invalid Bearer token.",
            },
        };
    }
    const expectedIssuer = getPublicBaseUrl(req).replace(/\/+$/, "");
    const expectedAudience = normalizeResourceUrl(getMcpResourceUrl(req));
    if (!expectedAudience) {
        return {
            ok: false,
            failure: {
                status: 401,
                error: "invalid_token",
                message: "Could not resolve MCP resource audience.",
            },
        };
    }
    try {
        const { payload } = await jwtVerify(rawToken, getSigningSecretBytes(), {
            algorithms: ["HS256"],
            issuer: expectedIssuer,
            audience: expectedAudience,
        });
        const uid = typeof payload.sub === "string" ? payload.sub.trim() : "";
        const grantId = typeof payload.jti === "string" ? payload.jti.trim() : "";
        const scopeStr = typeof payload.scope === "string" ? payload.scope : "";
        const tokenScopes = parseScopes(scopeStr);
        if (!uid || !grantId || tokenScopes.length === 0) {
            return {
                ok: false,
                failure: {
                    status: 401,
                    error: "invalid_token",
                    message: "Access token is missing required claims.",
                },
            };
        }
        // Immediate revocation check: confirm the underlying grant is still active in Firestore
        const grant = await getActiveOAuthGrant(grantId);
        if (!grant || grant.uid !== uid) {
            return {
                ok: false,
                failure: {
                    status: 401,
                    error: "invalid_token",
                    message: "Access token has been revoked.",
                },
            };
        }
        // Intersect token scopes with current grant scopes
        const grantScopeSet = new Set(grant.scopes);
        const effectiveScopes = tokenScopes.filter((s) => grantScopeSet.has(s));
        if (effectiveScopes.length === 0) {
            return {
                ok: false,
                failure: {
                    status: 403,
                    error: "insufficient_scope",
                    message: "This connection has no remaining authorized scopes.",
                },
            };
        }
        return {
            ok: true,
            context: {
                uid,
                scopes: effectiveScopes,
                authType: "oauth",
                actorId: grant.clientId,
                clientName: grant.clientName,
                resource: expectedAudience,
            },
        };
    }
    catch {
        return {
            ok: false,
            failure: {
                status: 401,
                error: "invalid_token",
                message: "Access token is invalid, expired, or issued for a different resource.",
            },
        };
    }
}
export function hasScope(auth, required) {
    return auth.scopes.includes(required);
}
