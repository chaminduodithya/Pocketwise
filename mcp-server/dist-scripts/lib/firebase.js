import { cert, getApps, initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
let cachedApp = null;
let cachedDb = null;
let cachedAuth = null;
function parsePositiveInt(raw, fallback, min, max) {
    const parsed = Number.parseInt(raw ?? "", 10);
    if (!Number.isFinite(parsed))
        return fallback;
    return Math.min(max, Math.max(min, parsed));
}
export function getFirebaseWebConfig() {
    const apiKey = process.env.FIREBASE_WEB_API_KEY?.trim() ?? "";
    const authDomain = process.env.FIREBASE_WEB_AUTH_DOMAIN?.trim() ?? "";
    const projectId = process.env.FIREBASE_PROJECT_ID?.trim() ?? "";
    if (!apiKey || !authDomain || !projectId)
        return null;
    return { apiKey, authDomain, projectId };
}
export function getConfig() {
    const databaseId = process.env.FIRESTORE_DATABASE_ID?.trim() ?? "";
    const allowedUserUid = process.env.ALLOWED_USER_UID?.trim() ?? "";
    const apiToken = process.env.MCP_API_TOKEN?.trim() ?? "";
    const oauthJwtSecret = process.env.OAUTH_JWT_SECRET?.trim() ?? "";
    const publicBaseUrl = (process.env.PUBLIC_BASE_URL?.trim() ?? "").replace(/\/+$/, "");
    if (!databaseId) {
        throw new Error("Missing required env var: FIRESTORE_DATABASE_ID.");
    }
    return {
        databaseId,
        allowedUserUid,
        apiToken,
        oauthJwtSecret,
        publicBaseUrl,
        rateLimitPerMinute: parsePositiveInt(process.env.MCP_RATE_LIMIT_PER_MIN, 60, 5, 600),
        clientTtlDays: parsePositiveInt(process.env.OAUTH_CLIENT_TTL_DAYS, 90, 1, 365),
        firebaseWebConfig: getFirebaseWebConfig(),
    };
}
export function ensureFirebaseApp() {
    if (cachedApp)
        return cachedApp;
    const existing = getApps();
    if (existing.length > 0) {
        cachedApp = existing[0];
        return cachedApp;
    }
    const rawServiceAccount = process.env.FIREBASE_SERVICE_ACCOUNT_JSON?.trim();
    if (!rawServiceAccount) {
        throw new Error("Missing required env var: FIREBASE_SERVICE_ACCOUNT_JSON.");
    }
    let parsed;
    try {
        parsed = JSON.parse(rawServiceAccount);
    }
    catch {
        throw new Error("FIREBASE_SERVICE_ACCOUNT_JSON is not valid JSON.");
    }
    if (typeof parsed.private_key === "string") {
        parsed.private_key = parsed.private_key.replace(/\\n/g, "\n");
    }
    cachedApp = initializeApp({
        credential: cert(parsed),
    });
    return cachedApp;
}
export function getPocketwiseDb() {
    if (cachedDb)
        return cachedDb;
    const { databaseId } = getConfig();
    cachedDb = getFirestore(ensureFirebaseApp(), databaseId);
    return cachedDb;
}
export function getPocketwiseAuth() {
    if (cachedAuth)
        return cachedAuth;
    cachedAuth = getAuth(ensureFirebaseApp());
    return cachedAuth;
}
