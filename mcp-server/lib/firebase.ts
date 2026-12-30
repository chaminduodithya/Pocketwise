import { cert, getApps, initializeApp, type ServiceAccount } from "firebase-admin/app";
import { getFirestore, type Firestore } from "firebase-admin/firestore";

export interface ServerConfig {
  databaseId: string;
  allowedUserUid: string;
  apiToken: string;
}

let cachedDb: Firestore | null = null;

export function getConfig(): ServerConfig {
  const databaseId = process.env.FIRESTORE_DATABASE_ID?.trim() ?? "";
  const allowedUserUid = process.env.ALLOWED_USER_UID?.trim() ?? "";
  const apiToken = process.env.MCP_API_TOKEN?.trim() ?? "";

  if (!databaseId || !allowedUserUid || !apiToken) {
    throw new Error(
      "Missing required env vars: FIRESTORE_DATABASE_ID, ALLOWED_USER_UID, and MCP_API_TOKEN must all be set."
    );
  }
  return { databaseId, allowedUserUid, apiToken };
}

export function getPocketwiseDb(): Firestore {
  if (cachedDb) return cachedDb;

  const { databaseId } = getConfig();

  if (getApps().length === 0) {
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

    initializeApp({
      credential: cert(parsed),
    });
  }

  cachedDb = getFirestore(getApps()[0]!, databaseId);
  return cachedDb;
}
