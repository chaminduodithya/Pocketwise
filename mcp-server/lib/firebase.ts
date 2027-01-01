import { cert, getApps, initializeApp, type App, type ServiceAccount } from "firebase-admin/app";
import { getAuth, type Auth } from "firebase-admin/auth";
import { getFirestore, type Firestore } from "firebase-admin/firestore";

export interface FirebaseWebConfig {
  apiKey: string;
  authDomain: string;
  projectId: string;
}

export interface ServerConfig {
  databaseId: string;
  allowedUserUid: string;
  apiToken: string;
  oauthJwtSecret: string;
  publicBaseUrl: string;
  rateLimitPerMinute: number;
  clientTtlDays: number;
  firebaseWebConfig: FirebaseWebConfig | null;
}

let cachedApp: App | null = null;
let cachedDb: Firestore | null = null;
let cachedAuth: Auth | null = null;

function parsePositiveInt(raw: string | undefined, fallback: number, min: number, max: number): number {
  const parsed = Number.parseInt(raw ?? "", 10);
  if (!Number.isFinite(parsed)) return fallback;
  return Math.min(max, Math.max(min, parsed));
}

export function getFirebaseWebConfig(): FirebaseWebConfig | null {
  const apiKey = process.env.FIREBASE_WEB_API_KEY?.trim() ?? "";
  const authDomain = process.env.FIREBASE_WEB_AUTH_DOMAIN?.trim() ?? "";
  const projectId = process.env.FIREBASE_PROJECT_ID?.trim() ?? "";
  if (!apiKey || !authDomain || !projectId) return null;
  return { apiKey, authDomain, projectId };
}

export function getConfig(): ServerConfig {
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

export function ensureFirebaseApp(): App {
  if (cachedApp) return cachedApp;
  const existing = getApps();
  if (existing.length > 0) {
    cachedApp = existing[0]!;
    return cachedApp;
  }

  const rawServiceAccount = process.env.FIREBASE_SERVICE_ACCOUNT_JSON?.trim();
  if (!rawServiceAccount) {
    throw new Error("Missing required env var: FIREBASE_SERVICE_ACCOUNT_JSON.");
  }

  let parsed: ServiceAccount & { private_key?: string };
  try {
    parsed = JSON.parse(rawServiceAccount) as ServiceAccount & { private_key?: string };
  } catch {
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

export function getPocketwiseDb(): Firestore {
  if (cachedDb) return cachedDb;
  const { databaseId } = getConfig();
  cachedDb = getFirestore(ensureFirebaseApp(), databaseId);
  return cachedDb;
}

export function getPocketwiseAuth(): Auth {
  if (cachedAuth) return cachedAuth;
  cachedAuth = getAuth(ensureFirebaseApp());
  return cachedAuth;
}
