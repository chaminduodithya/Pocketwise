import { getConfig } from "./firebase.js";
import { isLocalDevHostname, sha256Hex } from "./oauth-config.js";
export function setSecurityHeaders(res) {
    res.setHeader("X-Content-Type-Options", "nosniff");
    res.setHeader("X-Frame-Options", "DENY");
    res.setHeader("Referrer-Policy", "no-referrer");
    res.setHeader("Cache-Control", "no-store");
}
export function setHtmlCspHeaders(res) {
    setSecurityHeaders(res);
    res.setHeader("Content-Security-Policy", [
        "default-src 'self'",
        "script-src 'self' 'unsafe-inline' https://www.gstatic.com https://apis.google.com",
        "style-src 'self' 'unsafe-inline'",
        "connect-src 'self' https://identitytoolkit.googleapis.com https://securetoken.googleapis.com https://www.googleapis.com",
        "frame-src https://*.firebaseapp.com https://accounts.google.com",
        "img-src 'self' data: https:",
        "base-uri 'none'",
        "form-action 'self'",
        "frame-ancestors 'none'",
    ].join("; "));
}
export function sendJson(res, statusCode, body) {
    setSecurityHeaders(res);
    res.statusCode = statusCode;
    res.setHeader("Content-Type", "application/json; charset=utf-8");
    res.end(JSON.stringify(body));
}
export function sendHtml(res, statusCode, html) {
    setHtmlCspHeaders(res);
    res.statusCode = statusCode;
    res.setHeader("Content-Type", "text/html; charset=utf-8");
    res.end(html);
}
export function getPublicBaseUrl(req) {
    const configured = getConfig().publicBaseUrl;
    if (configured)
        return configured;
    const forwardedHost = firstHeaderValue(req.headers["x-forwarded-host"]);
    const rawHost = forwardedHost || req.headers.host || "localhost";
    const host = rawHost.split(",")[0].trim();
    const hostnameOnly = host.replace(/:\d+$/, "");
    const forwardedProto = firstHeaderValue(req.headers["x-forwarded-proto"]);
    const protocol = forwardedProto === "http" || forwardedProto === "https"
        ? forwardedProto
        : isLocalDevHostname(hostnameOnly)
            ? "http"
            : "https";
    return `${protocol}://${host}`.replace(/\/+$/, "");
}
export function getMcpResourceUrl(req) {
    return `${getPublicBaseUrl(req)}/mcp`;
}
export function getProtectedResourceMetadataUrl(req) {
    return `${getPublicBaseUrl(req)}/.well-known/oauth-protected-resource`;
}
export function getClientIpHash(req) {
    const forwarded = firstHeaderValue(req.headers["x-forwarded-for"]);
    const ip = (forwarded?.split(",")[0] ?? req.socket?.remoteAddress ?? "unknown").trim();
    return sha256Hex(`ip:${ip}`).slice(0, 32);
}
export function firstHeaderValue(val) {
    if (Array.isArray(val))
        return val[0];
    return val;
}
export function getQueryParam(req, name) {
    if (req.query && req.query[name] !== undefined) {
        const v = req.query[name];
        return Array.isArray(v) ? v[0] : v;
    }
    if (!req.url)
        return undefined;
    const parsed = new URL(req.url, "http://localhost");
    return parsed.searchParams.get(name) ?? undefined;
}
export async function readRawBody(req, maxBytes = 64 * 1024) {
    if (typeof req.body === "string")
        return req.body;
    if (Buffer.isBuffer(req.body))
        return req.body.toString("utf8");
    if (req.body && typeof req.body === "object") {
        return JSON.stringify(req.body);
    }
    const chunks = [];
    let total = 0;
    for await (const chunk of req) {
        const buf = Buffer.isBuffer(chunk) ? chunk : Buffer.from(chunk);
        total += buf.length;
        if (total > maxBytes) {
            throw new Error("Request body too large.");
        }
        chunks.push(buf);
    }
    return Buffer.concat(chunks).toString("utf8");
}
export async function parseRequestParams(req) {
    const contentType = (firstHeaderValue(req.headers["content-type"]) ?? "").toLowerCase();
    if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
        const out = {};
        for (const [k, v] of Object.entries(req.body)) {
            if (v !== undefined && v !== null)
                out[k] = String(v);
        }
        return out;
    }
    const raw = await readRawBody(req);
    if (!raw.trim())
        return {};
    if (contentType.includes("application/json")) {
        const parsed = JSON.parse(raw);
        const out = {};
        for (const [k, v] of Object.entries(parsed)) {
            if (v !== undefined && v !== null)
                out[k] = String(v);
        }
        return out;
    }
    const params = new URLSearchParams(raw);
    const out = {};
    for (const [k, v] of params.entries()) {
        out[k] = v;
    }
    return out;
}
export async function parseJsonBody(req, maxBytes = 32 * 1024) {
    if (req.body && typeof req.body === "object" && !Buffer.isBuffer(req.body)) {
        return req.body;
    }
    const raw = await readRawBody(req, maxBytes);
    if (!raw.trim())
        return {};
    return JSON.parse(raw);
}
export function extractBearerToken(req) {
    const header = firstHeaderValue(req.headers.authorization);
    if (!header)
        return null;
    const match = /^Bearer\s+(.+)$/i.exec(header.trim());
    if (!match)
        return null;
    const token = match[1].trim();
    return token.length > 0 ? token : null;
}
export function extractClientBasicOrBodyCredentials(req, params) {
    const header = firstHeaderValue(req.headers.authorization);
    if (header && /^Basic\s+/i.test(header)) {
        try {
            const decoded = Buffer.from(header.replace(/^Basic\s+/i, "").trim(), "base64").toString("utf8");
            const colonIdx = decoded.indexOf(":");
            if (colonIdx > 0) {
                return {
                    clientId: decodeURIComponent(decoded.slice(0, colonIdx)),
                    clientSecret: decodeURIComponent(decoded.slice(colonIdx + 1)),
                };
            }
        }
        catch {
            // Fall through to body params
        }
    }
    return {
        clientId: params.client_id,
        clientSecret: params.client_secret,
    };
}
