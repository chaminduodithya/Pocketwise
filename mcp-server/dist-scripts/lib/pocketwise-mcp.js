import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { randomUUID } from "node:crypto";
import { FieldValue, } from "firebase-admin/firestore";
import { z } from "zod";
import { checkRateLimit, writeAuditLog } from "./auth-store.js";
import { getConfig, getPocketwiseDb } from "./firebase.js";
import { hasScope } from "./tokens.js";
function ok(payload) {
    return {
        content: [
            {
                type: "text",
                text: JSON.stringify(payload, null, 2),
            },
        ],
    };
}
function fail(message) {
    return {
        isError: true,
        content: [
            {
                type: "text",
                text: message,
            },
        ],
    };
}
function bankBalanceEffect(paymentMethod, type, amount) {
    if (paymentMethod.trim().toLowerCase() === "cash")
        return 0;
    return type === "INCOME" ? amount : -amount;
}
function monthRangeMillis(year, monthZeroBased) {
    const start = Date.UTC(year, monthZeroBased, 1, 0, 0, 0, 0);
    const end = Date.UTC(year, monthZeroBased + 1, 1, 0, 0, 0, 0);
    return { start, end };
}
async function deleteCollectionInBatches(db, collectionRef, batchSize = 400) {
    let deleted = 0;
    while (true) {
        const snap = await collectionRef.limit(batchSize).get();
        if (snap.empty)
            break;
        const batch = db.batch();
        for (const doc of snap.docs) {
            batch.delete(doc.ref);
        }
        await batch.commit();
        deleted += snap.size;
        if (snap.size < batchSize)
            break;
    }
    return deleted;
}
async function enforceToolAccess(auth, tool, requiredScope, isWrite) {
    if (!hasScope(auth, requiredScope)) {
        if (isWrite) {
            await writeAuditLog({
                uid: auth.uid,
                tool,
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "denied",
                errorCode: "insufficient_scope",
            });
        }
        return {
            allowed: false,
            response: fail(`insufficient_scope: '${tool}' requires '${requiredScope}'.`),
        };
    }
    const limit = getConfig().rateLimitPerMinute;
    const rl = await checkRateLimit({
        bucketKey: `mcp_user:${auth.uid}`,
        limit,
        windowMs: 60_000,
    });
    if (!rl.allowed) {
        if (isWrite) {
            await writeAuditLog({
                uid: auth.uid,
                tool,
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "denied",
                errorCode: "rate_limited",
            });
        }
        return {
            allowed: false,
            response: fail("Rate limit exceeded. Please wait a minute and try again."),
        };
    }
    return { allowed: true };
}
function rejectUidInjection(extra) {
    if (!extra || typeof extra !== "object")
        return null;
    const obj = extra;
    if ("uid" in obj || "userId" in obj || "user_id" in obj) {
        return "User identity is derived strictly from your auth token and cannot be passed as an argument.";
    }
    return null;
}
export function createPocketwiseMcpServer(auth) {
    const uid = auth.uid;
    const server = new McpServer({
        name: "pocketwise-mcp",
        version: "2.0.0",
    });
    server.tool("get_financial_summary", "Get Pocketwise account balance, current-month income/expenses/savings, 50/30/20 bucket totals, active savings goals count, and pending Koko/Mintpay installments. Scope: pocketwise:read.", {}, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "get_financial_summary", "pocketwise:read", false);
        if (!gate.allowed)
            return gate.response;
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const now = new Date();
            const { start, end } = monthRangeMillis(now.getUTCFullYear(), now.getUTCMonth());
            const [profileSnap, txSnap, catSnap, goalSnap, instSnap] = await Promise.all([
                userRef.get(),
                userRef
                    .collection("transactions")
                    .where("occurredAtMillis", ">=", start)
                    .where("occurredAtMillis", "<", end)
                    .get(),
                userRef.collection("categories").get(),
                userRef.collection("goals").get(),
                userRef.collection("installments").where("paid", "==", false).get(),
            ]);
            const bucketByCategory = new Map();
            for (const doc of catSnap.docs) {
                const data = doc.data();
                if (typeof data.name === "string" && typeof data.budgetBucket === "string") {
                    bucketByCategory.set(data.name.toLowerCase(), data.budgetBucket);
                }
            }
            let monthIncome = 0;
            let monthExpense = 0;
            const bucketTotals = { NEEDS: 0, WANTS: 0, SAVINGS: 0 };
            for (const doc of txSnap.docs) {
                const data = doc.data();
                const amount = typeof data.amount === "number" ? data.amount : 0;
                if (data.type === "INCOME") {
                    monthIncome += amount;
                }
                else {
                    monthExpense += amount;
                    const cat = typeof data.categoryName === "string" ? data.categoryName.toLowerCase() : "";
                    const bucket = bucketByCategory.get(cat) ?? "WANTS";
                    bucketTotals[bucket] = (bucketTotals[bucket] ?? 0) + amount;
                }
            }
            const profile = profileSnap.data() ?? {};
            const pendingInstallments = instSnap.docs.map((d) => d.data());
            const pendingInstallmentTotal = pendingInstallments.reduce((sum, item) => sum + (typeof item.amount === "number" ? item.amount : 0), 0);
            const activeGoals = goalSnap.docs.filter((d) => d.data().purchased !== true);
            return ok({
                currency: "LKR",
                displayName: profile.displayName ?? "",
                bankName: profile.bankName ?? "",
                bankBalance: typeof profile.bankBalance === "number" ? profile.bankBalance : 0,
                monthlySalaryBudget: typeof profile.monthlySalaryBudget === "number" ? profile.monthlySalaryBudget : 0,
                currentMonth: `${now.getUTCFullYear()}-${String(now.getUTCMonth() + 1).padStart(2, "0")}`,
                monthIncome,
                monthExpense,
                monthNetSaved: monthIncome - monthExpense,
                bucketSpending: bucketTotals,
                activeGoalsCount: activeGoals.length,
                pendingInstallmentsCount: pendingInstallments.length,
                pendingInstallmentTotal,
            });
        }
        catch {
            return fail("Failed to load financial summary.");
        }
    });
    server.tool("list_transactions", "List recent Pocketwise transactions with optional filters for type (INCOME/EXPENSE), category, or search text. Scope: pocketwise:read.", {
        limit: z.number().int().min(1).max(100).default(20),
        type: z.enum(["ALL", "INCOME", "EXPENSE"]).default("ALL"),
        category: z.string().max(60).optional(),
        search: z.string().max(80).optional(),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "list_transactions", "pocketwise:read", false);
        if (!gate.allowed)
            return gate.response;
        const { limit, type, category, search } = args;
        try {
            const db = getPocketwiseDb();
            const snap = await db
                .collection("users")
                .doc(uid)
                .collection("transactions")
                .orderBy("occurredAtMillis", "desc")
                .limit(Math.min(Math.max(limit * 3, 50), 200))
                .get();
            const catFilter = category?.trim().toLowerCase();
            const searchFilter = search?.trim().toLowerCase();
            const items = snap.docs
                .map((doc) => ({ id: doc.id, ...doc.data() }))
                .filter((tx) => {
                if (type !== "ALL" && tx.type !== type)
                    return false;
                if (catFilter && String(tx.categoryName ?? "").toLowerCase() !== catFilter)
                    return false;
                if (searchFilter) {
                    const title = String(tx.title ?? "").toLowerCase();
                    const notes = String(tx.notes ?? "").toLowerCase();
                    if (!title.includes(searchFilter) && !notes.includes(searchFilter))
                        return false;
                }
                return true;
            })
                .slice(0, limit)
                .map((tx) => ({
                id: tx.id,
                title: tx.title,
                amount: tx.amount,
                type: tx.type,
                categoryName: tx.categoryName,
                paymentMethod: tx.paymentMethod,
                dateIso: typeof tx.occurredAtMillis === "number"
                    ? new Date(tx.occurredAtMillis).toISOString()
                    : null,
                notes: tx.notes ?? "",
            }));
            return ok({ count: items.length, currency: "LKR", transactions: items });
        }
        catch {
            return fail("Failed to list transactions.");
        }
    });
    server.tool("add_transaction", "Add a new expense or income transaction in LKR to Pocketwise and update bank balance automatically (Cash transactions do not change bank balance). Scope: pocketwise:write.", {
        title: z.string().min(1).max(120),
        amount: z.number().finite().positive().max(1_000_000_000),
        type: z.enum(["EXPENSE", "INCOME"]).default("EXPENSE"),
        categoryName: z.string().min(1).max(60).default("Other"),
        paymentMethod: z.string().min(1).max(60).default("Debit Card"),
        notes: z.string().max(1000).default(""),
        dateIso: z.string().max(64).optional(),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "add_transaction", "pocketwise:write", true);
        if (!gate.allowed)
            return gate.response;
        const { title, amount, type, categoryName, paymentMethod, notes, dateIso } = args;
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const txId = `tx_${randomUUID()}`;
            const txRef = userRef.collection("transactions").doc(txId);
            let occurredAtMillis = Date.now();
            if (dateIso) {
                const parsed = Date.parse(dateIso);
                if (Number.isFinite(parsed) && parsed > 0) {
                    occurredAtMillis = parsed;
                }
            }
            const delta = bankBalanceEffect(paymentMethod, type, amount);
            const newBalance = await db.runTransaction(async (txn) => {
                const profileSnap = await txn.get(userRef);
                txn.set(txRef, {
                    userId: uid,
                    title: title.trim(),
                    amount,
                    type,
                    categoryName: categoryName.trim(),
                    paymentMethod: paymentMethod.trim(),
                    occurredAtMillis,
                    notes: notes.trim(),
                    createdAt: FieldValue.serverTimestamp(),
                    updatedAt: FieldValue.serverTimestamp(),
                });
                const currentBalance = typeof profileSnap.data()?.bankBalance === "number"
                    ? profileSnap.data().bankBalance
                    : 0;
                const updatedBalance = Math.max(0, currentBalance + delta);
                if (profileSnap.exists && delta !== 0) {
                    txn.update(userRef, {
                        bankBalance: updatedBalance,
                        updatedAt: FieldValue.serverTimestamp(),
                    });
                }
                return updatedBalance;
            });
            await writeAuditLog({
                uid,
                tool: "add_transaction",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                saved: true,
                id: txId,
                title: title.trim(),
                amount,
                type,
                categoryName: categoryName.trim(),
                paymentMethod: paymentMethod.trim(),
                dateIso: new Date(occurredAtMillis).toISOString(),
                updatedBankBalance: newBalance,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "add_transaction",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "write_failed",
            });
            return fail("Failed to save transaction.");
        }
    });
    server.tool("list_goals", "List Pocketwise savings goals with target amount, allocated amount, remaining amount, and purchased status. Scope: pocketwise:read.", {
        includePurchased: z.boolean().default(false),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "list_goals", "pocketwise:read", false);
        if (!gate.allowed)
            return gate.response;
        const { includePurchased } = args;
        try {
            const db = getPocketwiseDb();
            const snap = await db.collection("users").doc(uid).collection("goals").get();
            const goals = snap.docs
                .map((doc) => ({ id: doc.id, ...doc.data() }))
                .filter((g) => includePurchased || g.purchased !== true)
                .map((g) => {
                const target = typeof g.targetAmount === "number" ? g.targetAmount : 0;
                const allocated = typeof g.allocatedAmount === "number" ? g.allocatedAmount : 0;
                return {
                    id: g.id,
                    name: g.name,
                    targetAmount: target,
                    allocatedAmount: allocated,
                    remainingAmount: Math.max(0, target - allocated),
                    progressPercent: target > 0 ? Math.min(100, Math.round((allocated / target) * 100)) : 0,
                    purchased: Boolean(g.purchased),
                    storeLabel: g.storeLabel ?? "",
                    storeUrl: g.storeUrl ?? "",
                    notes: g.notes ?? "",
                };
            });
            return ok({ count: goals.length, currency: "LKR", goals });
        }
        catch {
            return fail("Failed to list goals.");
        }
    });
    server.tool("list_installments", "List Koko and Mintpay BNPL installment plans and upcoming due dates. Scope: pocketwise:read.", {
        pendingOnly: z.boolean().default(true),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "list_installments", "pocketwise:read", false);
        if (!gate.allowed)
            return gate.response;
        const { pendingOnly } = args;
        try {
            const db = getPocketwiseDb();
            const base = db.collection("users").doc(uid).collection("installments");
            const snap = pendingOnly
                ? await base.where("paid", "==", false).get()
                : await base.get();
            const items = snap.docs
                .map((doc) => ({ id: doc.id, ...doc.data() }))
                .sort((a, b) => Number(a.dueDateMillis ?? 0) - Number(b.dueDateMillis ?? 0))
                .map((i) => ({
                id: i.id,
                provider: i.provider,
                title: i.title,
                installment: `${i.installmentNumber}/${i.totalInstallments}`,
                amount: i.amount,
                totalPurchaseAmount: i.totalPurchaseAmount,
                feeAmount: i.feeAmount ?? 0,
                dueDateIso: typeof i.dueDateMillis === "number" ? new Date(i.dueDateMillis).toISOString() : null,
                paid: Boolean(i.paid),
                categoryName: i.categoryName,
            }));
            return ok({ count: items.length, currency: "LKR", installments: items });
        }
        catch {
            return fail("Failed to list installments.");
        }
    });
    server.tool("mark_installment_paid", "Mark a pending Koko or Mintpay installment as paid, record the linked expense transaction, and update bank balance. Scope: pocketwise:write.", {
        installmentId: z
            .string()
            .min(1)
            .max(128)
            .regex(/^[a-zA-Z0-9_-]+$/, "Invalid installment ID format"),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "mark_installment_paid", "pocketwise:write", true);
        if (!gate.allowed)
            return gate.response;
        const { installmentId } = args;
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const instRef = userRef.collection("installments").doc(installmentId);
            const txId = `tx_${randomUUID()}`;
            const txRef = userRef.collection("transactions").doc(txId);
            const nowMillis = Date.now();
            const result = await db.runTransaction(async (txn) => {
                const [instSnap, profileSnap] = await Promise.all([
                    txn.get(instRef),
                    txn.get(userRef),
                ]);
                if (!instSnap.exists) {
                    return { notFound: true };
                }
                const inst = instSnap.data();
                if (inst.paid === true) {
                    return { alreadyPaid: true };
                }
                const amount = typeof inst.amount === "number" ? inst.amount : 0;
                const provider = inst.provider === "Mintpay" ? "Mintpay" : "Koko";
                const title = `${String(inst.title ?? "Installment")} (${inst.installmentNumber}/${inst.totalInstallments})`;
                txn.set(txRef, {
                    userId: uid,
                    title,
                    amount,
                    type: "EXPENSE",
                    categoryName: String(inst.categoryName ?? "Shopping"),
                    paymentMethod: provider,
                    occurredAtMillis: nowMillis,
                    notes: String(inst.notes ?? `${provider} installment payment`),
                    createdAt: FieldValue.serverTimestamp(),
                    updatedAt: FieldValue.serverTimestamp(),
                });
                txn.update(instRef, {
                    paid: true,
                    paidAtMillis: nowMillis,
                    linkedTransactionCloudId: txId,
                    updatedAt: FieldValue.serverTimestamp(),
                });
                const currentBalance = typeof profileSnap.data()?.bankBalance === "number"
                    ? profileSnap.data().bankBalance
                    : 0;
                const updatedBalance = Math.max(0, currentBalance - amount);
                if (profileSnap.exists) {
                    txn.update(userRef, {
                        bankBalance: updatedBalance,
                        updatedAt: FieldValue.serverTimestamp(),
                    });
                }
                return { notFound: false, alreadyPaid: false, title, amount, provider, updatedBalance };
            });
            if (result.notFound) {
                await writeAuditLog({
                    uid,
                    tool: "mark_installment_paid",
                    authType: auth.authType,
                    actorId: auth.actorId,
                    clientName: auth.clientName,
                    status: "error",
                    errorCode: "not_found",
                });
                return fail("Installment not found.");
            }
            if (result.alreadyPaid) {
                await writeAuditLog({
                    uid,
                    tool: "mark_installment_paid",
                    authType: auth.authType,
                    actorId: auth.actorId,
                    clientName: auth.clientName,
                    status: "error",
                    errorCode: "already_paid",
                });
                return fail("That installment is already marked paid.");
            }
            await writeAuditLog({
                uid,
                tool: "mark_installment_paid",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                paid: true,
                installmentId,
                transactionId: txId,
                title: result.title,
                amount: result.amount,
                provider: result.provider,
                updatedBalance: result.updatedBalance,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "mark_installment_paid",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "write_failed",
            });
            return fail("Failed to mark installment paid.");
        }
    });
    server.tool("list_categories", "List Pocketwise expense/income categories and their 50/30/20 budget buckets (NEEDS, WANTS, SAVINGS). Scope: pocketwise:read.", {}, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "list_categories", "pocketwise:read", false);
        if (!gate.allowed)
            return gate.response;
        try {
            const db = getPocketwiseDb();
            const snap = await db.collection("users").doc(uid).collection("categories").get();
            const categories = snap.docs.map((doc) => ({
                id: doc.id,
                name: doc.data().name,
                budgetBucket: doc.data().budgetBucket,
                defaultCategory: Boolean(doc.data().defaultCategory),
            }));
            return ok({ count: categories.length, categories });
        }
        catch {
            return fail("Failed to list categories.");
        }
    });
    server.tool("delete_transaction", "Delete a single Pocketwise transaction by its document ID and revert its effect on bank balance (Cash transactions do not change bank balance). Scope: pocketwise:write.", {
        transactionId: z
            .string()
            .min(1)
            .max(128)
            .regex(/^[a-zA-Z0-9_-]+$/, "Invalid transaction ID format"),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "delete_transaction", "pocketwise:write", true);
        if (!gate.allowed)
            return gate.response;
        const { transactionId } = args;
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const txRef = userRef.collection("transactions").doc(transactionId);
            const result = await db.runTransaction(async (txn) => {
                const [txSnap, profileSnap] = await Promise.all([
                    txn.get(txRef),
                    txn.get(userRef),
                ]);
                if (!txSnap.exists) {
                    return { notFound: true };
                }
                const tx = txSnap.data();
                const amount = typeof tx.amount === "number" ? tx.amount : 0;
                const type = tx.type === "INCOME" ? "INCOME" : "EXPENSE";
                const paymentMethod = String(tx.paymentMethod ?? "Debit Card");
                const title = String(tx.title ?? "");
                const revertDelta = -bankBalanceEffect(paymentMethod, type, amount);
                txn.delete(txRef);
                const currentBalance = typeof profileSnap.data()?.bankBalance === "number"
                    ? profileSnap.data().bankBalance
                    : 0;
                const updatedBalance = Math.max(0, currentBalance + revertDelta);
                if (profileSnap.exists && revertDelta !== 0) {
                    txn.update(userRef, {
                        bankBalance: updatedBalance,
                        updatedAt: FieldValue.serverTimestamp(),
                    });
                }
                return { notFound: false, title, amount, type, paymentMethod, updatedBankBalance: updatedBalance };
            });
            if (result.notFound) {
                await writeAuditLog({
                    uid,
                    tool: "delete_transaction",
                    authType: auth.authType,
                    actorId: auth.actorId,
                    clientName: auth.clientName,
                    status: "error",
                    errorCode: "not_found",
                });
                return fail("Transaction not found.");
            }
            await writeAuditLog({
                uid,
                tool: "delete_transaction",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                deleted: true,
                transactionId,
                title: result.title,
                amount: result.amount,
                type: result.type,
                paymentMethod: result.paymentMethod,
                updatedBankBalance: result.updatedBankBalance,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "delete_transaction",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "write_failed",
            });
            return fail("Failed to delete transaction.");
        }
    });
    server.tool("reset_all_data", "Destructively delete ALL transactions, savings goals, and Koko/Mintpay installments in Firestore for the signed-in user and reset bankBalance and monthlySalaryBudget to 0. Requires scope pocketwise:danger AND confirm=true.", {
        confirm: z
            .boolean()
            .describe("Must be true to permanently delete all transactions, goals, and installments and reset balances to 0."),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "reset_all_data", "pocketwise:danger", true);
        if (!gate.allowed)
            return gate.response;
        if (args.confirm !== true) {
            await writeAuditLog({
                uid,
                tool: "reset_all_data",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "denied",
                errorCode: "missing_confirm",
            });
            return fail("Reset cancelled: pass confirm=true to delete all transactions, goals, and installments and reset balances to 0.");
        }
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const [deletedTransactions, deletedGoals, deletedInstallments] = await Promise.all([
                deleteCollectionInBatches(db, userRef.collection("transactions")),
                deleteCollectionInBatches(db, userRef.collection("goals")),
                deleteCollectionInBatches(db, userRef.collection("installments")),
            ]);
            const profileSnap = await userRef.get();
            if (profileSnap.exists) {
                await userRef.update({
                    bankBalance: 0,
                    monthlySalaryBudget: 0,
                    updatedAt: FieldValue.serverTimestamp(),
                });
            }
            await writeAuditLog({
                uid,
                tool: "reset_all_data",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                reset: true,
                currency: "LKR",
                deletedTransactions,
                deletedGoals,
                deletedInstallments,
                bankBalance: 0,
                monthlySalaryBudget: 0,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "reset_all_data",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "reset_failed",
            });
            return fail("Failed to reset user data.");
        }
    });
    server.tool("update_profile", "Update the signed-in user's Pocketwise profile document in Firestore (displayName, bankName, bankBalance, monthlySalaryBudget). At least one field is required. Scope: pocketwise:write.", {
        displayName: z.string().trim().min(1).max(60).optional(),
        bankName: z.string().trim().min(1).max(80).optional(),
        bankBalance: z.number().finite().min(0).max(1_000_000_000).optional(),
        monthlySalaryBudget: z.number().finite().min(0).max(1_000_000_000).optional(),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "update_profile", "pocketwise:write", true);
        if (!gate.allowed)
            return gate.response;
        const { displayName, bankName, bankBalance, monthlySalaryBudget } = args;
        const updates = {};
        if (displayName !== undefined)
            updates.displayName = displayName;
        if (bankName !== undefined)
            updates.bankName = bankName;
        if (bankBalance !== undefined)
            updates.bankBalance = bankBalance;
        if (monthlySalaryBudget !== undefined)
            updates.monthlySalaryBudget = monthlySalaryBudget;
        if (Object.keys(updates).length === 0) {
            return fail("Provide at least one field to update: displayName, bankName, bankBalance, or monthlySalaryBudget.");
        }
        try {
            const db = getPocketwiseDb();
            const userRef = db.collection("users").doc(uid);
            const updatedProfile = await db.runTransaction(async (txn) => {
                const snap = await txn.get(userRef);
                const existing = snap.data() ?? {};
                const merged = {
                    displayName: displayName ??
                        (typeof existing.displayName === "string" && existing.displayName.trim().length > 0
                            ? existing.displayName
                            : "User"),
                    bankName: bankName ??
                        (typeof existing.bankName === "string" && existing.bankName.trim().length > 0
                            ? existing.bankName
                            : "Bank"),
                    bankBalance: bankBalance ??
                        (typeof existing.bankBalance === "number" ? existing.bankBalance : 0),
                    monthlySalaryBudget: monthlySalaryBudget ??
                        (typeof existing.monthlySalaryBudget === "number"
                            ? existing.monthlySalaryBudget
                            : 0),
                    currency: "LKR",
                };
                if (snap.exists) {
                    txn.update(userRef, {
                        ...updates,
                        updatedAt: FieldValue.serverTimestamp(),
                    });
                }
                else {
                    txn.set(userRef, {
                        userId: uid,
                        ...merged,
                        createdAt: FieldValue.serverTimestamp(),
                        updatedAt: FieldValue.serverTimestamp(),
                    });
                }
                return merged;
            });
            await writeAuditLog({
                uid,
                tool: "update_profile",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                updated: true,
                profile: updatedProfile,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "update_profile",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "write_failed",
            });
            return fail("Failed to update profile.");
        }
    });
    server.tool("delete_goal", "Delete a single Pocketwise savings goal by its document ID. Scope: pocketwise:write.", {
        goalId: z
            .string()
            .min(1)
            .max(128)
            .regex(/^[a-zA-Z0-9_-]+$/, "Invalid goal ID format"),
    }, async (args) => {
        const uidErr = rejectUidInjection(args);
        if (uidErr)
            return fail(uidErr);
        const gate = await enforceToolAccess(auth, "delete_goal", "pocketwise:write", true);
        if (!gate.allowed)
            return gate.response;
        const { goalId } = args;
        try {
            const db = getPocketwiseDb();
            const goalRef = db.collection("users").doc(uid).collection("goals").doc(goalId);
            const result = await db.runTransaction(async (txn) => {
                const snap = await txn.get(goalRef);
                if (!snap.exists) {
                    return { notFound: true };
                }
                const data = snap.data();
                txn.delete(goalRef);
                return {
                    notFound: false,
                    name: typeof data.name === "string" ? data.name : "",
                    targetAmount: typeof data.targetAmount === "number" ? data.targetAmount : 0,
                    allocatedAmount: typeof data.allocatedAmount === "number" ? data.allocatedAmount : 0,
                };
            });
            if (result.notFound) {
                await writeAuditLog({
                    uid,
                    tool: "delete_goal",
                    authType: auth.authType,
                    actorId: auth.actorId,
                    clientName: auth.clientName,
                    status: "error",
                    errorCode: "not_found",
                });
                return fail("Goal not found.");
            }
            await writeAuditLog({
                uid,
                tool: "delete_goal",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "success",
            });
            return ok({
                deleted: true,
                goalId,
                name: result.name,
                targetAmount: result.targetAmount,
                allocatedAmount: result.allocatedAmount,
            });
        }
        catch {
            await writeAuditLog({
                uid,
                tool: "delete_goal",
                authType: auth.authType,
                actorId: auth.actorId,
                clientName: auth.clientName,
                status: "error",
                errorCode: "write_failed",
            });
            return fail("Failed to delete goal.");
        }
    });
    return server;
}
