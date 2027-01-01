import { createHash, randomBytes, timingSafeEqual } from "node:crypto";
import { isIP } from "node:net";
export const ALL_SCOPES = ["pocketwise:read", "pocketwise:write", "pocketwise:danger"];
export const DEFAULT_CONSENT_SCOPES = [
    "pocketwise:read",
    "pocketwise:write",
];
export const SCOPE_DESCRIPTIONS = {
    "pocketwise:read": {
        label: "Read your finances",
        detail: "View your balance, monthly summary, transactions, categories, goals, and installments.",
    },
    "pocketwise:write": {
        label: "Update your finances",
        detail: "Add transactions, mark installments paid, delete individual transactions or goals, and update profile settings.",
    },
    "pocketwise:danger": {
        label: "Reset all account data",
        detail: "Allows permanently wiping all transactions, goals, and installments via reset_all_data (still requires confirm=true).",
        danger: true,
    },
};
export const ACCESS_TOKEN_TTL_SECONDS = 3600; // 1 hour
export const AUTH_CODE_TTL_SECONDS = 300; // 5 minutes
export const REFRESH_TOKEN_TTL_SECONDS = 60 * 60 * 24 * 30; // 30 days
export const MAX_CIMD_BYTES = 32 * 1024;
export const CIMD_TIMEOUT_MS = 3000;
export function isValidScope(value) {
    return ALL_SCOPES.includes(value);
}
export function parseScopes(raw) {
    const parts = Array.isArray(raw)
        ? raw
        : typeof raw === "string"
            ? raw.split(/[\s,]+/)
            : [];
    const unique = new Set();
    for (const part of parts) {
        const trimmed = part.trim();
        if (trimmed && isValidScope(trimmed)) {
            unique.add(trimmed);
        }
    }
    return Array.from(unique);
}
export function normalizeScopesForDefaultConsent(requested) {
    if (!requested || !requested.trim()) {
        return { valid: [...DEFAULT_CONSENT_SCOPES], invalid: [], dangerRequested: false };
    }
    const tokens = requested
        .split(/\s+/)
        .map((t) => t.trim())
        .filter(Boolean);
    const valid = new Set();
    const invalid = [];
    for (const token of tokens) {
        if (isValidScope(token)) {
            valid.add(token);
        }
        else {
            invalid.push(token);
        }
    }
    return {
        valid: Array.from(valid),
        invalid,
        dangerRequested: valid.has("pocketwise:danger"),
    };
}
export function sha256Hex(value) {
    return createHash("sha256").update(value, "utf8").digest("hex");
}
export function sha256Base64Url(value) {
    return createHash("sha256").update(value, "utf8").digest("base64url");
}
export function randomToken(byteLength = 32) {
    return randomBytes(byteLength).toString("base64url");
}
export function safeEqual(a, b) {
    const bufA = Buffer.from(a, "utf8");
    const bufB = Buffer.from(b, "utf8");
    if (bufA.length !== bufB.length)
        return false;
    return timingSafeEqual(bufA, bufB);
}
export function verifyPkceS256(codeVerifier, codeChallenge) {
    // RFC 7636 verifier: 43..128 unreserved URI chars
    if (!/^[A-Za-z0-9\-._~]{43,128}$/.test(codeVerifier))
        return false;
    if (!/^[A-Za-z0-9\-_]{43,128}$/.test(codeChallenge))
        return false;
    const computed = sha256Base64Url(codeVerifier);
    return safeEqual(computed, codeChallenge);
}
export function isLocalDevHostname(hostname) {
    const lower = hostname.toLowerCase();
    return lower === "localhost" || lower === "127.0.0.1" || lower === "[::1]";
}
export function validateRedirectUri(rawUri) {
    if (typeof rawUri !== "string" || rawUri.length === 0 || rawUri.length > 2048) {
        return { ok: false, error: "Invalid redirect URI length." };
    }
    if (rawUri.includes("*")) {
        return { ok: false, error: "Wildcard redirect URIs are not permitted." };
    }
    let parsed;
    try {
        parsed = new URL(rawUri);
    }
    catch {
        return { ok: false, error: "Redirect URI must be a valid absolute URL." };
    }
    if (parsed.hash) {
        return { ok: false, error: "Redirect URI must not contain a fragment." };
    }
    if (parsed.username || parsed.password) {
        return { ok: false, error: "Redirect URI must not contain credentials." };
    }
    const protocol = parsed.protocol.toLowerCase();
    if (protocol === "https:") {
        return { ok: true, normalized: parsed.toString() };
    }
    if (protocol === "http:" && isLocalDevHostname(parsed.hostname)) {
        return { ok: true, normalized: parsed.toString() };
    }
    return { ok: false, error: "Redirect URI must use https:// (http:// is allowed only for localhost/127.0.0.1)." };
}
export function isExactRedirectUriMatch(provided, registeredList) {
    const check = validateRedirectUri(provided);
    if (!check.ok)
        return false;
    return registeredList.some((registered) => {
        const regCheck = validateRedirectUri(registered);
        if (!regCheck.ok)
            return false;
        // Exact string equality per OAuth 2.1 Section 4.1.1 / 2.3.1
        return provided === registered || check.normalized === regCheck.normalized;
    });
}
export function normalizeResourceUrl(raw) {
    try {
        const parsed = new URL(raw);
        const protocol = parsed.protocol.toLowerCase();
        if (protocol !== "https:" && !(protocol === "http:" && isLocalDevHostname(parsed.hostname))) {
            return null;
        }
        if (parsed.hash || parsed.search || parsed.username || parsed.password) {
            return null;
        }
        // Trim trailing slash for consistent audience comparison
        const cleaned = `${parsed.origin}${parsed.pathname}`.replace(/\/+$/, "");
        return cleaned;
    }
    catch {
        return null;
    }
}
export function isPrivateOrBlockedHost(hostname) {
    const lower = hostname.toLowerCase().replace(/^\[|\]$/g, "");
    if (lower === "localhost" ||
        lower.endsWith(".localhost") ||
        lower.endsWith(".local") ||
        lower.endsWith(".internal") ||
        lower === "metadata.google.internal") {
        return true;
    }
    const ipType = isIP(lower);
    if (ipType === 4) {
        const octets = lower.split(".").map((o) => Number.parseInt(o, 10));
        if (octets.length !== 4 || octets.some((o) => !Number.isFinite(o)))
            return true;
        const [a, b] = octets;
        if (a === 0 || a === 10 || a === 127)
            return true;
        if (a === 169 && b === 254)
            return true; // link-local / cloud metadata
        if (a === 172 && b >= 16 && b <= 31)
            return true;
        if (a === 192 && b === 168)
            return true;
        if (a === 100 && b >= 64 && b <= 127)
            return true; // CGNAT
        if (a >= 224)
            return true; // multicast/reserved
    }
    else if (ipType === 6) {
        if (lower === "::1" ||
            lower === "::" ||
            lower.startsWith("fc") ||
            lower.startsWith("fd") ||
            lower.startsWith("fe8") ||
            lower.startsWith("fe9") ||
            lower.startsWith("fea") ||
            lower.startsWith("feb") ||
            lower.startsWith("::ffff:127.") ||
            lower.startsWith("::ffff:10.") ||
            lower.startsWith("::ffff:169.254.") ||
            lower.startsWith("::ffff:192.168.")) {
            return true;
        }
    }
    return false;
}
export function isClientIdMetadataUrl(clientId) {
    if (!clientId.startsWith("https://"))
        return false;
    try {
        const parsed = new URL(clientId);
        if (parsed.protocol !== "https:")
            return false;
        if (!parsed.pathname || parsed.pathname === "/")
            return false;
        if (parsed.username || parsed.password || parsed.hash)
            return false;
        if (isPrivateOrBlockedHost(parsed.hostname))
            return false;
        return true;
    }
    catch {
        return false;
    }
}
export function escapeHtml(input) {
    return input
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}
export function sanitizeJsonForScriptTag(value) {
    return JSON.stringify(value)
        .replaceAll("<", "\\u003c")
        .replaceAll(">", "\\u003e")
        .replaceAll("&", "\\u0026")
        .replaceAll("\u2028", "\\u2028")
        .replaceAll("\u2029", "\\u2029");
}
