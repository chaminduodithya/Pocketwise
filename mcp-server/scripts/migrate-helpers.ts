export interface TransactionSummary {
  count: number;
  incomeTotal: number;
  expenseTotal: number;
  netTotal: number;
  mismatchedUserIdCount: number;
}

export interface MigrationArgs {
  targetUid: string;
  sourceUid: string | null;
  targetEmail: string | null;
  dryRun: boolean;
  force: boolean;
  checkLegacyRoot: boolean;
}

const UID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;

export function validateUid(raw: string, label: string): string {
  const trimmed = raw.trim();
  if (!UID_REGEX.test(trimmed)) {
    throw new Error(`${label} must be 1-128 chars containing only letters, numbers, '_' or '-'.`);
  }
  return trimmed;
}

export function parseMigrationArgs(argv: string[], env: NodeJS.ProcessEnv): MigrationArgs {
  let targetUid = env.MY_UID?.trim() || env.TARGET_UID?.trim() || "";
  let sourceUid: string | null = env.SOURCE_UID?.trim() || null;
  let targetEmail: string | null = env.TARGET_EMAIL?.trim() || null;
  let dryRun = true;
  let explicitExecute = false;
  let force = false;
  let checkLegacyRoot = true;

  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i]!;
    if (arg === "--dry-run") {
      dryRun = true;
    } else if (arg === "--execute") {
      explicitExecute = true;
      dryRun = false;
    } else if (arg === "--force") {
      force = true;
    } else if (arg === "--no-legacy-root") {
      checkLegacyRoot = false;
    } else if (arg === "--target-uid" && argv[i + 1]) {
      targetUid = argv[++i]!.trim();
    } else if (arg.startsWith("--target-uid=")) {
      targetUid = arg.slice("--target-uid=".length).trim();
    } else if (arg === "--source-uid" && argv[i + 1]) {
      sourceUid = argv[++i]!.trim();
    } else if (arg.startsWith("--source-uid=")) {
      sourceUid = arg.slice("--source-uid=".length).trim();
    } else if (arg === "--target-email" && argv[i + 1]) {
      targetEmail = argv[++i]!.trim();
    } else if (arg.startsWith("--target-email=")) {
      targetEmail = arg.slice("--target-email=".length).trim();
    }
  }

  if (!targetUid) {
    throw new Error(
      "Missing target UID. Pass MY_UID=<your_firebase_uid> or --target-uid <your_firebase_uid>."
    );
  }
  const validatedTarget = validateUid(targetUid, "MY_UID / --target-uid");
  const validatedSource = sourceUid ? validateUid(sourceUid, "SOURCE_UID / --source-uid") : null;

  if (validatedSource && validatedSource === validatedTarget) {
    throw new Error("SOURCE_UID and MY_UID cannot be identical; omit SOURCE_UID for in-place userId audit/remap.");
  }

  // Require explicit --execute to perform writes so accidental runs default to --dry-run.
  if (!explicitExecute) {
    dryRun = true;
  }

  return {
    targetUid: validatedTarget,
    sourceUid: validatedSource,
    targetEmail: targetEmail && targetEmail.length <= 254 ? targetEmail : null,
    dryRun,
    force,
    checkLegacyRoot,
  };
}

export function summarizeTransactions(
  docs: Array<{ id: string; data: Record<string, unknown> }>,
  expectedUid: string
): TransactionSummary {
  let incomeTotal = 0;
  let expenseTotal = 0;
  let mismatchedUserIdCount = 0;

  for (const doc of docs) {
    const amount = typeof doc.data.amount === "number" && Number.isFinite(doc.data.amount)
      ? doc.data.amount
      : 0;
    if (doc.data.type === "INCOME") {
      incomeTotal += amount;
    } else if (doc.data.type === "EXPENSE") {
      expenseTotal += amount;
    }
    if (doc.data.userId !== expectedUid) {
      mismatchedUserIdCount += 1;
    }
  }

  const round2 = (n: number) => Math.round(n * 100) / 100;
  const rInc = round2(incomeTotal);
  const rExp = round2(expenseTotal);
  return {
    count: docs.length,
    incomeTotal: rInc,
    expenseTotal: rExp,
    netTotal: round2(rInc - rExp),
    mismatchedUserIdCount,
  };
}

export function remapDocumentToUser(
  data: Record<string, unknown>,
  targetUid: string,
  extra: { email?: string | null; isProfile?: boolean; serverTimestamp: unknown }
): Record<string, unknown> {
  const copy: Record<string, unknown> = { ...data };
  // Never store an explicit "id" field inside Firestore documents (conflicts with @DocumentId).
  delete copy.id;
  copy.userId = targetUid;
  if (!("createdAt" in copy) || copy.createdAt == null) {
    copy.createdAt = extra.serverTimestamp;
  }
  copy.updatedAt = extra.serverTimestamp;
  if (extra.isProfile && extra.email) {
    copy.email = extra.email;
  }
  return copy;
}

export function compareSummaries(
  before: TransactionSummary,
  after: TransactionSummary
): { ok: boolean; mismatches: string[] } {
  const mismatches: string[] = [];
  if (after.count < before.count) {
    mismatches.push(`Transaction count decreased: expected >= ${before.count}, got ${after.count}`);
  }
  if (Math.abs(after.incomeTotal - before.incomeTotal) > 0.01) {
    mismatches.push(`Income total mismatch: expected ${before.incomeTotal}, got ${after.incomeTotal}`);
  }
  if (Math.abs(after.expenseTotal - before.expenseTotal) > 0.01) {
    mismatches.push(`Expense total mismatch: expected ${before.expenseTotal}, got ${after.expenseTotal}`);
  }
  if (after.mismatchedUserIdCount > 0) {
    mismatches.push(`${after.mismatchedUserIdCount} target transactions still have mismatched userId`);
  }
  return { ok: mismatches.length === 0, mismatches };
}
