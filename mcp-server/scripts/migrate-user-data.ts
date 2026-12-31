import { cert, getApps, initializeApp, type ServiceAccount } from "firebase-admin/app";
import { FieldValue, getFirestore, type Firestore } from "firebase-admin/firestore";
import {
  compareSummaries,
  parseMigrationArgs,
  remapDocumentToUser,
  summarizeTransactions,
  type MigrationArgs,
} from "./migrate-helpers.js";

const SUBCOLLECTIONS = ["transactions", "goals", "installments", "categories"] as const;
type SubcollectionName = (typeof SUBCOLLECTIONS)[number];

interface DocEntry {
  id: string;
  data: Record<string, unknown>;
}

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

async function readCollection(ref: FirebaseFirestore.CollectionReference): Promise<DocEntry[]> {
  const snap = await ref.get();
  return snap.docs.map((d) => ({ id: d.id, data: d.data() as Record<string, unknown> }));
}

async function writeBatchDocs(
  db: Firestore,
  targetRef: FirebaseFirestore.CollectionReference,
  docs: DocEntry[],
  targetUid: string
): Promise<number> {
  let written = 0;
  for (let i = 0; i < docs.length; i += 400) {
    const chunk = docs.slice(i, i + 400);
    const batch = db.batch();
    for (const doc of chunk) {
      const remapped = remapDocumentToUser(doc.data, targetUid, {
        serverTimestamp: FieldValue.serverTimestamp(),
      });
      batch.set(targetRef.doc(doc.id), remapped, { merge: false });
    }
    await batch.commit();
    written += chunk.length;
  }
  return written;
}

function countMismatchedUserId(docs: DocEntry[], expectedUid: string): number {
  return docs.filter((d) => d.data.userId !== expectedUid).length;
}

function mergeSources(existingTarget: DocEntry[], incoming: DocEntry[]): DocEntry[] {
  const byId = new Map<string, DocEntry>();
  for (const doc of incoming) byId.set(doc.id, doc);
  for (const doc of existingTarget) byId.set(doc.id, doc);
  return Array.from(byId.values());
}

async function main(): Promise<void> {
  const args: MigrationArgs = parseMigrationArgs(process.argv.slice(2), process.env);
  const { db, databaseId } = initAdminFirestore();

  const userRef = db.collection("users").doc(args.targetUid);
  const markerRef = db.collection("mcpMigrationLogs").doc(`${args.targetUid}_v1`);

  console.log("=== Pocketwise Firestore Migration ===");
  console.log(`Database ID : ${databaseId}`);
  console.log(`Target UID  : ${args.targetUid}`);
  console.log(`Source UID  : ${args.sourceUid ?? "(none — auditing target + legacy root collections)"}`);
  console.log(`Mode        : ${args.dryRun ? "DRY RUN (no writes)" : "EXECUTE (writing copies; sources untouched)"}`);
  console.log("");

  const markerSnap = await markerRef.get();
  if (markerSnap.exists && !args.force && !args.dryRun) {
    const prev = markerSnap.data() ?? {};
    throw new Error(
      `Migration marker '${markerRef.id}' already exists (completed at ${prev.completedAtIso ?? "unknown"}). ` +
        "Refusing to run twice. Pass --force only if you intentionally need to re-run."
    );
  }
  if (markerSnap.exists) {
    console.log(
      `Note: migration marker '${markerRef.id}' already exists. ${args.force ? "Continuing because --force was set." : "Dry-run continues for inspection only."}\n`
    );
  }

  // Read existing target state
  const targetProfileSnap = await userRef.get();
  const targetProfile = targetProfileSnap.exists
    ? (targetProfileSnap.data() as Record<string, unknown>)
    : null;
  const targetSubs: Record<SubcollectionName, DocEntry[]> = {
    transactions: [],
    goals: [],
    installments: [],
    categories: [],
  };
  for (const sub of SUBCOLLECTIONS) {
    targetSubs[sub] = await readCollection(userRef.collection(sub));
  }

  // Gather source docs (never deletes originals)
  let sourceProfile: Record<string, unknown> | null = null;
  let sourceProfileLabel = "";
  const sourceSubs: Record<SubcollectionName, DocEntry[]> = {
    transactions: [],
    goals: [],
    installments: [],
    categories: [],
  };

  if (args.sourceUid) {
    const srcUserRef = db.collection("users").doc(args.sourceUid);
    const srcProfSnap = await srcUserRef.get();
    if (srcProfSnap.exists) {
      sourceProfile = srcProfSnap.data() as Record<string, unknown>;
      sourceProfileLabel = `users/${args.sourceUid}`;
    }
    for (const sub of SUBCOLLECTIONS) {
      sourceSubs[sub] = await readCollection(srcUserRef.collection(sub));
    }
  } else if (args.checkLegacyRoot) {
    const legacyProfSnap = await db.collection("profile").doc("default").get();
    if (legacyProfSnap.exists) {
      sourceProfile = legacyProfSnap.data() as Record<string, unknown>;
      sourceProfileLabel = "profile/default";
    }
    for (const sub of SUBCOLLECTIONS) {
      const legacyDocs = await readCollection(db.collection(sub));
      if (legacyDocs.length > 0) {
        sourceSubs[sub] = legacyDocs;
        console.log(`Found legacy root collection '/${sub}': ${legacyDocs.length} doc(s)`);
      }
    }
  }

  // Merge planned final target state (preserving any existing target docs)
  const plannedSubs: Record<SubcollectionName, DocEntry[]> = {
    transactions: mergeSources(targetSubs.transactions, sourceSubs.transactions),
    goals: mergeSources(targetSubs.goals, sourceSubs.goals),
    installments: mergeSources(targetSubs.installments, sourceSubs.installments),
    categories: mergeSources(targetSubs.categories, sourceSubs.categories),
  };

  const beforeTargetTx = summarizeTransactions(targetSubs.transactions, args.targetUid);
  const sourceTx = summarizeTransactions(sourceSubs.transactions, args.targetUid);
  const plannedTx = summarizeTransactions(plannedSubs.transactions, args.targetUid);

  console.log("--- Profile ---");
  console.log(`Existing target profile : ${targetProfile ? "YES" : "NO"} (userId=${String(targetProfile?.userId ?? "none")}, bankBalance=${String(targetProfile?.bankBalance ?? 0)})`);
  if (sourceProfile) {
    console.log(`Source profile (${sourceProfileLabel}): YES (userId=${String(sourceProfile.userId ?? "none")}, bankBalance=${String(sourceProfile.bankBalance ?? 0)})`);
  }

  console.log("\n--- Collection Counts & userId Audit ---");
  for (const sub of SUBCOLLECTIONS) {
    const targetMis = countMismatchedUserId(targetSubs[sub], args.targetUid);
    const srcCount = sourceSubs[sub].length;
    console.log(
      `${sub.padEnd(14)} target=${targetSubs[sub].length} (mismatched userId=${targetMis}), source=${srcCount}, planned=${plannedSubs[sub].length}`
    );
  }

  console.log("\n--- Transaction Totals (LKR) ---");
  console.log(
    `Existing target : count=${beforeTargetTx.count}, income=${beforeTargetTx.incomeTotal.toFixed(2)}, expense=${beforeTargetTx.expenseTotal.toFixed(2)}, net=${beforeTargetTx.netTotal.toFixed(2)}`
  );
  if (sourceTx.count > 0) {
    console.log(
      `Source to copy  : count=${sourceTx.count}, income=${sourceTx.incomeTotal.toFixed(2)}, expense=${sourceTx.expenseTotal.toFixed(2)}, net=${sourceTx.netTotal.toFixed(2)}`
    );
  }
  console.log(
    `Planned after   : count=${plannedTx.count}, income=${plannedTx.incomeTotal.toFixed(2)}, expense=${plannedTx.expenseTotal.toFixed(2)}, net=${plannedTx.netTotal.toFixed(2)}, mismatchedUserIdToFix=${plannedTx.mismatchedUserIdCount}`
  );

  const profileNeedsWrite =
    (sourceProfile != null && targetProfile == null) ||
    (targetProfile != null && targetProfile.userId !== args.targetUid) ||
    (targetProfile != null && args.targetEmail != null && targetProfile.email !== args.targetEmail);

  const docsToWrite: Record<SubcollectionName, DocEntry[]> = {
    transactions: [],
    goals: [],
    installments: [],
    categories: [],
  };

  for (const sub of SUBCOLLECTIONS) {
    const targetIds = new Set(targetSubs[sub].map((d) => d.id));
    const fromSource = sourceSubs[sub].filter((d) => !targetIds.has(d.id));
    const targetToRemap = targetSubs[sub].filter((d) => d.data.userId !== args.targetUid);
    docsToWrite[sub] = [...fromSource, ...targetToRemap];
  }

  console.log("\n--- Planned Writes ---");
  console.log(`profile        : ${profileNeedsWrite ? "UPDATE/CREATE" : "skip"}`);
  for (const sub of SUBCOLLECTIONS) {
    console.log(`${sub.padEnd(14)} : ${docsToWrite[sub].length} doc(s)`);
  }

  if (args.dryRun) {
    console.log("\nDry run complete. No Firestore data was modified.");
    console.log("When everything above looks correct, re-run with --execute to copy/remap and verify.");
    return;
  }

  // Execute non-destructive migration (sources are never deleted)
  if (profileNeedsWrite) {
    const baseProfile = targetProfile ?? sourceProfile;
    if (baseProfile) {
      const remappedProfile = remapDocumentToUser(baseProfile, args.targetUid, {
        email: args.targetEmail,
        isProfile: true,
        serverTimestamp: FieldValue.serverTimestamp(),
      });
      await userRef.set(remappedProfile, { merge: false });
      console.log(`Wrote profile users/${args.targetUid}`);
    }
  }

  for (const sub of SUBCOLLECTIONS) {
    if (docsToWrite[sub].length > 0) {
      const count = await writeBatchDocs(db, userRef.collection(sub), docsToWrite[sub], args.targetUid);
      console.log(`Wrote ${count} doc(s) to users/${args.targetUid}/${sub}`);
    }
  }

  // Post-migration verification
  console.log("\n--- Post-Migration Verification ---");
  const afterTxs = await readCollection(userRef.collection("transactions"));
  const afterSummary = summarizeTransactions(afterTxs, args.targetUid);
  const check = compareSummaries(plannedTx, afterSummary);

  console.log(
    `After target    : count=${afterSummary.count}, income=${afterSummary.incomeTotal.toFixed(2)}, expense=${afterSummary.expenseTotal.toFixed(2)}, net=${afterSummary.netTotal.toFixed(2)}, mismatchedUserId=${afterSummary.mismatchedUserIdCount}`
  );

  for (const sub of SUBCOLLECTIONS) {
    if (sub === "transactions") continue;
    const afterDocs = await readCollection(userRef.collection(sub));
    const afterMis = countMismatchedUserId(afterDocs, args.targetUid);
    if (afterDocs.length < plannedSubs[sub].length || afterMis > 0) {
      check.ok = false;
      check.mismatches.push(
        `${sub}: expected >= ${plannedSubs[sub].length} docs with userId=${args.targetUid}, got ${afterDocs.length} (mismatched=${afterMis})`
      );
    }
  }

  if (!check.ok) {
    throw new Error(`VERIFICATION FAILED:\n- ${check.mismatches.join("\n- ")}`);
  }

  await markerRef.set({
    targetUid: args.targetUid,
    sourceUid: args.sourceUid,
    completedAtIso: new Date().toISOString(),
    completedAt: FieldValue.serverTimestamp(),
    verifiedCounts: {
      transactions: afterSummary.count,
      incomeTotal: afterSummary.incomeTotal,
      expenseTotal: afterSummary.expenseTotal,
    },
  });

  console.log("\nVERIFICATION PASSED. Source documents were NOT deleted.");
  console.log("Open Pocketwise signed in as this account and confirm all counts and balances match.");
  console.log("Only after confirming, delete any old source/global collections manually in Firebase Console.");
}

main().catch((err) => {
  console.error("\nMigration failed:", err instanceof Error ? err.message : err);
  process.exit(1);
});
