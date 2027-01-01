import assert from "node:assert/strict";
import { test } from "node:test";
import { compareSummaries, parseMigrationArgs, remapDocumentToUser, summarizeTransactions, } from "./migrate-helpers.js";
test("parseMigrationArgs defaults to dry-run and requires MY_UID", () => {
    assert.throws(() => parseMigrationArgs([], {}), /Missing target UID/);
    const dry = parseMigrationArgs([], { MY_UID: "uid_chamindu_1" });
    assert.equal(dry.targetUid, "uid_chamindu_1");
    assert.equal(dry.dryRun, true);
    assert.equal(dry.force, false);
    const exec = parseMigrationArgs(["--execute", "--source-uid", "old_uid_9"], {
        MY_UID: "uid_chamindu_1",
    });
    assert.equal(exec.dryRun, false);
    assert.equal(exec.sourceUid, "old_uid_9");
    assert.throws(() => parseMigrationArgs(["--source-uid", "same_uid"], { MY_UID: "same_uid" }), /cannot be identical/);
    assert.throws(() => parseMigrationArgs([], { MY_UID: "bad/uid" }), /1-128 chars/);
});
test("summarizeTransactions calculates exact LKR totals and flags mismatched userIds", () => {
    const summary = summarizeTransactions([
        { id: "1", data: { type: "INCOME", amount: 85000, userId: "uid_a" } },
        { id: "2", data: { type: "EXPENSE", amount: 2450.5, userId: "placeholder" } },
        { id: "3", data: { type: "EXPENSE", amount: 500.25, userId: "uid_a" } },
    ], "uid_a");
    assert.deepEqual(summary, {
        count: 3,
        incomeTotal: 85000,
        expenseTotal: 2950.75,
        netTotal: 82049.25,
        mismatchedUserIdCount: 1,
    });
});
test("remapDocumentToUser sets target userId, drops id, and preserves createdAt", () => {
    const sentinel = { __ts: true };
    const existingCreated = { __existing: true };
    const remapped = remapDocumentToUser({ id: "tx_1", userId: "old_uid", title: "Lunch", createdAt: existingCreated }, "uid_new", { serverTimestamp: sentinel });
    assert.equal("id" in remapped, false);
    assert.equal(remapped.userId, "uid_new");
    assert.equal(remapped.createdAt, existingCreated);
    assert.equal(remapped.updatedAt, sentinel);
    assert.equal(remapped.title, "Lunch");
});
test("compareSummaries detects count, total, and userId mismatches", () => {
    const before = {
        count: 37,
        incomeTotal: 150000,
        expenseTotal: 42350.5,
        netTotal: 107649.5,
        mismatchedUserIdCount: 2,
    };
    const goodAfter = { ...before, mismatchedUserIdCount: 0 };
    assert.equal(compareSummaries(before, goodAfter).ok, true);
    const badAfter = { ...goodAfter, count: 36, expenseTotal: 42000 };
    const res = compareSummaries(before, badAfter);
    assert.equal(res.ok, false);
    assert.equal(res.mismatches.length, 2);
});
