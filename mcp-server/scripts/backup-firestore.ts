import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { cert, getApps, initializeApp, type ServiceAccount } from "firebase-admin/app";
import { getFirestore, Timestamp, type Firestore } from "firebase-admin/firestore";

const USER_SUBCOLLECTIONS = ["transactions", "goals", "installments", "categories"] as const;
const LEGACY_ROOT_COLLECTIONS = ["profile", "transactions", "goals", "installments", "categories"] as const;

function initAdminFirestore(): { db: Firestore; databaseId: string } {
  const databaseId = process.env.FIRESTORE_DATABASE_ID?.trim() ?? "";
  const rawServiceAccount = process.env.FIREBASE_SERVICE_ACCOUNT_JSON?.trim() ?? "";
  if (!databaseId || !rawServiceAccount) {
    throw new Error(
      "Missing required env vars: FIRESTORE_DATABASE_ID and FIREBASE_SERVICE_ACCOUNT_JSON must be set."
    );
  }

  if (getApps().length === 0) {
    let parsed: ServiceAccount & { private_key?: string };
    try {
      parsed = JSON.parse(rawServiceAccount) as ServiceAccount & { private_key?: string };
    } catch {
      throw new Error("FIREBASE_SERVICE_ACCOUNT_JSON is not valid JSON.");
    }
    if (typeof parsed.private_key === "string") {
      parsed.private_key = parsed.private_key.replace(/\\n/g, "\n");
    }
    initializeApp({ credential: cert(parsed) });
  }

  return { db: getFirestore(getApps()[0]!, databaseId), databaseId };
}

function serializeValue(value: unknown): unknown {
  if (value instanceof Timestamp) {
    return { __firestoreTimestamp: value.toDate().toISOString() };
  }
  if (Array.isArray(value)) {
    return value.map(serializeValue);
  }
  if (value !== null && typeof value === "object") {
    const out: Record<string, unknown> = {};
    for (const [k, v] of Object.entries(value as Record<string, unknown>)) {
      out[k] = serializeValue(v);
    }
    return out;
  }
  return value;
}

function parseOutputPath(argv: string[]): string {
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i]!;
    if (arg === "--out" && argv[i + 1]) {
      return resolve(argv[++i]!);
    }
    if (arg.startsWith("--out=")) {
      return resolve(arg.slice("--out=".length));
    }
  }
  const stamp = new Date().toISOString().replace(/[:.]/g, "-");
  return resolve(`mcp-server/backups/pocketwise-backup-${stamp}.json`);
}

async function dumpCollection(
  ref: FirebaseFirestore.CollectionReference
): Promise<Array<{ id: string; data: Record<string, unknown> }>> {
  const snap = await ref.get();
  return snap.docs.map((doc) => ({
    id: doc.id,
    data: serializeValue(doc.data()) as Record<string, unknown>,
  }));
}

async function main(): Promise<void> {
  const outPath = parseOutputPath(process.argv.slice(2));
  const { db, databaseId } = initAdminFirestore();

  console.log("=== Pocketwise Free Local Firestore Backup (Read-Only) ===");
  console.log(`Database ID : ${databaseId}`);

  const users: Record<
    string,
    {
      profile: Record<string, unknown>;
      subcollections: Record<string, Array<{ id: string; data: Record<string, unknown> }>>;
    }
  > = {};

  const usersSnap = await db.collection("users").get();
  for (const userDoc of usersSnap.docs) {
    const subcollections: Record<string, Array<{ id: string; data: Record<string, unknown> }>> = {};
    for (const sub of USER_SUBCOLLECTIONS) {
      subcollections[sub] = await dumpCollection(userDoc.ref.collection(sub));
    }
    users[userDoc.id] = {
      profile: serializeValue(userDoc.data()) as Record<string, unknown>,
      subcollections,
    };
  }

  const legacyRoot: Record<string, Array<{ id: string; data: Record<string, unknown> }>> = {};
  for (const col of LEGACY_ROOT_COLLECTIONS) {
    const docs = await dumpCollection(db.collection(col));
    if (docs.length > 0) {
      legacyRoot[col] = docs;
    }
  }

  const payload = {
    exportedAt: new Date().toISOString(),
    databaseId,
    users,
    legacyRoot,
  };

  mkdirSync(dirname(outPath), { recursive: true });
  writeFileSync(outPath, JSON.stringify(payload, null, 2), { encoding: "utf8", mode: 0o600 });

  console.log(`Users backed up : ${usersSnap.size}`);
  for (const [uid, entry] of Object.entries(users)) {
    const counts = USER_SUBCOLLECTIONS.map((s) => `${s}=${entry.subcollections[s]?.length ?? 0}`).join(", ");
    console.log(`  users/${uid}: ${counts}`);
  }
  const legacyKeys = Object.keys(legacyRoot);
  if (legacyKeys.length > 0) {
    console.log("Legacy root collections:");
    for (const key of legacyKeys) {
      console.log(`  /${key}: ${legacyRoot[key]!.length} doc(s)`);
    }
  }
  console.log(`\nSaved backup to: ${outPath}`);
  console.log("Keep this file private (it contains your financial data) and do not commit it to Git.");
}

main().catch((err) => {
  console.error("\nBackup failed:", err instanceof Error ? err.message : err);
  process.exit(1);
});
