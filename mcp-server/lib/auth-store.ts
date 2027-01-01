import { FieldValue } from "firebase-admin/firestore";
import { getConfig, getPocketwiseDb } from "./firebase.js";
import {
  AUTH_CODE_TTL_SECONDS,
  CIMD_TIMEOUT_MS,
  MAX_CIMD_BYTES,
  REFRESH_TOKEN_TTL_SECONDS,
  isClientIdMetadataUrl,
  isPrivateOrBlockedHost,
  parseScopes,
  randomToken,
  safeEqual,
  sha256Hex,
  validateRedirectUri,
  type PocketwiseScope,
} from "./oauth-config.js";

export interface OAuthClientRecord {
  clientId: string;
  clientName: string;
  redirectUris: string[];
  grantTypes: string[];
  responseTypes: string[];
  tokenEndpointAuthMethod: "none" | "client_secret_post" | "client_secret_basic";
  clientSecretHash?: string;
  scope?: string;
  clientUri?: string;
  logoUri?: string;
  createdAtMillis: number;
  expiresAtMillis: number;
  source: "dcr" | "cimd";
}

export interface OAuthCodeRecord {
  codeHash: string;
  clientId: string;
  clientName: string;
  redirectUri: string;
  uid: string;
  scopes: PocketwiseScope[];
  resource: string;
  codeChallenge: string;
  codeChallengeMethod: "S256";
  createdAtMillis: number;
  expiresAtMillis: number;
  used: boolean;
}

export interface OAuthGrantRecord {
  grantId: string;
  uid: string;
  clientId: string;
  clientName: string;
  scopes: PocketwiseScope[];
  resource: string;
  createdAtMillis: number;
  lastUsedAtMillis: number;
  expiresAtMillis: number;
  revoked: boolean;
  revokedAtMillis?: number;
  activeTokenHash?: string;
}

export interface PersonalAccessTokenRecord {
  tokenId: string;
  uid: string;
  name: string;
  prefix: string;
  tokenHash: string;
  scopes: PocketwiseScope[];
  createdAtMillis: number;
  expiresAtMillis: number;
  lastUsedAtMillis?: number;
  revoked: boolean;
  revokedAtMillis?: number;
}

export type AuditAuthType = "oauth" | "pat" | "legacy_shared_token";

export async function cleanupExpiredOAuthClients(maxDeletes = 25): Promise<number> {
  const db = getPocketwiseDb();
  const now = Date.now();
  const snap = await db
    .collection("oauthClients")
    .where("expiresAtMillis", "<", now)
    .limit(maxDeletes)
    .get();
  if (snap.empty) return 0;
  const batch = db.batch();
  for (const doc of snap.docs) {
    batch.delete(doc.ref);
  }
  await batch.commit();
  return snap.size;
}

export async function registerOAuthClient(input: {
  clientName: string;
  redirectUris: string[];
  tokenEndpointAuthMethod?: "none" | "client_secret_post" | "client_secret_basic";
  scope?: string;
  clientUri?: string;
  logoUri?: string;
}): Promise<{ client: OAuthClientRecord; plainClientSecret?: string }> {
  const db = getPocketwiseDb();
  const now = Date.now();
  const ttlDays = getConfig().clientTtlDays;
  const clientId = `pw_cli_${randomToken(18)}`;
  const authMethod = input.tokenEndpointAuthMethod ?? "none";

  let plainClientSecret: string | undefined;
  let clientSecretHash: string | undefined;
  if (authMethod !== "none") {
    plainClientSecret = `pw_sec_${randomToken(32)}`;
    clientSecretHash = sha256Hex(plainClientSecret);
  }

  const record: OAuthClientRecord = {
    clientId,
    clientName: input.clientName.trim().slice(0, 80) || "MCP Client",
    redirectUris: input.redirectUris,
    grantTypes: ["authorization_code", "refresh_token"],
    responseTypes: ["code"],
    tokenEndpointAuthMethod: authMethod,
    ...(clientSecretHash ? { clientSecretHash } : {}),
    ...(input.scope ? { scope: input.scope } : {}),
    ...(input.clientUri ? { clientUri: input.clientUri } : {}),
    ...(input.logoUri ? { logoUri: input.logoUri } : {}),
    createdAtMillis: now,
    expiresAtMillis: now + ttlDays * 24 * 60 * 60 * 1000,
    source: "dcr",
  };

  await db.collection("oauthClients").doc(clientId).set({
    ...record,
    createdAt: FieldValue.serverTimestamp(),
  });

  // Opportunistic expired-client cleanup (non-blocking failure)
  void cleanupExpiredOAuthClients(15).catch(() => {});

  return { client: record, plainClientSecret };
}

async function fetchClientIdMetadataDocument(clientIdUrl: string): Promise<OAuthClientRecord | null> {
  if (!isClientIdMetadataUrl(clientIdUrl)) return null;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), CIMD_TIMEOUT_MS);
  try {
    const response = await fetch(clientIdUrl, {
      method: "GET",
      redirect: "error",
      headers: { Accept: "application/json" },
      signal: controller.signal,
    });
    if (!response.ok) return null;

    const reader = response.body?.getReader();
    if (!reader) return null;
    const chunks: Uint8Array[] = [];
    let received = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      received += value.byteLength;
      if (received > MAX_CIMD_BYTES) return null;
      chunks.push(value);
    }
    const text = Buffer.concat(chunks).toString("utf8");
    const parsed = JSON.parse(text) as Record<string, unknown>;
    if (parsed.client_id !== clientIdUrl) return null;
    if (!Array.isArray(parsed.redirect_uris) || parsed.redirect_uris.length === 0) return null;

    const redirectUris: string[] = [];
    for (const rawUri of parsed.redirect_uris) {
      if (typeof rawUri !== "string") return null;
      const check = validateRedirectUri(rawUri);
      if (!check.ok) return null;
      redirectUris.push(check.normalized);
    }

    const authMethodRaw = parsed.token_endpoint_auth_method;
    const authMethod: OAuthClientRecord["tokenEndpointAuthMethod"] =
      authMethodRaw === "client_secret_post" || authMethodRaw === "client_secret_basic"
        ? authMethodRaw
        : "none";
    if (authMethod !== "none") {
      // CIMD clients are public PKCE clients
      return null;
    }

    const clientName =
      typeof parsed.client_name === "string" && parsed.client_name.trim()
        ? parsed.client_name.trim().slice(0, 80)
        : new URL(clientIdUrl).hostname;

    let safeClientUri: string | undefined;
    if (typeof parsed.client_uri === "string") {
      try {
        const u = new URL(parsed.client_uri);
        if (u.protocol === "https:" && !isPrivateOrBlockedHost(u.hostname)) {
          safeClientUri = u.toString();
        }
      } catch {
        // Ignore invalid optional URL
      }
    }

    const now = Date.now();
    return {
      clientId: clientIdUrl,
      clientName,
      redirectUris,
      grantTypes: ["authorization_code", "refresh_token"],
      responseTypes: ["code"],
      tokenEndpointAuthMethod: "none",
      ...(typeof parsed.scope === "string" ? { scope: parsed.scope } : {}),
      ...(safeClientUri ? { clientUri: safeClientUri } : {}),
      createdAtMillis: now,
      expiresAtMillis: now + 60 * 60 * 1000, // short cache
      source: "cimd",
    };
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}

export async function getOAuthClient(clientId: string): Promise<OAuthClientRecord | null> {
  if (!clientId || clientId.length > 512) return null;

  if (clientId.startsWith("https://")) {
    return fetchClientIdMetadataDocument(clientId);
  }

  if (!/^[A-Za-z0-9_-]{8,128}$/.test(clientId)) return null;
  const db = getPocketwiseDb();
  const snap = await db.collection("oauthClients").doc(clientId).get();
  if (!snap.exists) return null;
  const data = snap.data() as OAuthClientRecord;
  if (typeof data.expiresAtMillis === "number" && data.expiresAtMillis < Date.now()) {
    void snap.ref.delete().catch(() => {});
    return null;
  }
  return data;
}

export async function createAuthorizationCode(input: {
  clientId: string;
  clientName: string;
  redirectUri: string;
  uid: string;
  scopes: PocketwiseScope[];
  resource: string;
  codeChallenge: string;
}): Promise<string> {
  const db = getPocketwiseDb();
  const rawCode = `pw_code_${randomToken(32)}`;
  const codeHash = sha256Hex(rawCode);
  const now = Date.now();

  const record: OAuthCodeRecord = {
    codeHash,
    clientId: input.clientId,
    clientName: input.clientName,
    redirectUri: input.redirectUri,
    uid: input.uid,
    scopes: input.scopes,
    resource: input.resource,
    codeChallenge: input.codeChallenge,
    codeChallengeMethod: "S256",
    createdAtMillis: now,
    expiresAtMillis: now + AUTH_CODE_TTL_SECONDS * 1000,
    used: false,
  };

  await db.collection("oauthCodes").doc(codeHash).set({
    ...record,
    createdAt: FieldValue.serverTimestamp(),
  });

  return rawCode;
}

export async function consumeAuthorizationCode(rawCode: string): Promise<OAuthCodeRecord | null> {
  if (!rawCode || rawCode.length > 256) return null;
  const db = getPocketwiseDb();
  const codeHash = sha256Hex(rawCode);
  const ref = db.collection("oauthCodes").doc(codeHash);

  return db.runTransaction(async (txn) => {
    const snap = await txn.get(ref);
    if (!snap.exists) return null;
    const data = snap.data() as OAuthCodeRecord;
    if (data.used === true) return null;
    if (typeof data.expiresAtMillis !== "number" || data.expiresAtMillis < Date.now()) {
      txn.delete(ref);
      return null;
    }
    txn.update(ref, {
      used: true,
      usedAtMillis: Date.now(),
    });
    return data;
  });
}

export async function createOAuthGrantAndRefreshToken(input: {
  uid: string;
  clientId: string;
  clientName: string;
  scopes: PocketwiseScope[];
  resource: string;
}): Promise<{ grantId: string; refreshToken: string; expiresAtMillis: number }> {
  const db = getPocketwiseDb();
  const now = Date.now();
  const expiresAtMillis = now + REFRESH_TOKEN_TTL_SECONDS * 1000;
  const grantId = `gr_${randomToken(18)}`;
  const rawRefresh = `pw_rt_${randomToken(36)}`;
  const tokenHash = sha256Hex(rawRefresh);

  const grantRef = db.collection("oauthRefreshTokens").doc(`grant_${grantId}`);
  const tokenRef = db.collection("oauthRefreshTokens").doc(`rt_${tokenHash}`);

  const batch = db.batch();
  batch.set(grantRef, {
    type: "grant",
    grantId,
    uid: input.uid,
    clientId: input.clientId,
    clientName: input.clientName,
    scopes: input.scopes,
    resource: input.resource,
    createdAtMillis: now,
    lastUsedAtMillis: now,
    expiresAtMillis,
    revoked: false,
    activeTokenHash: tokenHash,
    createdAt: FieldValue.serverTimestamp(),
  });
  batch.set(tokenRef, {
    type: "token",
    tokenHash,
    grantId,
    uid: input.uid,
    clientId: input.clientId,
    clientName: input.clientName,
    scopes: input.scopes,
    resource: input.resource,
    createdAtMillis: now,
    expiresAtMillis,
    revoked: false,
    used: false,
    createdAt: FieldValue.serverTimestamp(),
  });
  await batch.commit();

  return { grantId, refreshToken: rawRefresh, expiresAtMillis };
}

export async function getActiveOAuthGrant(grantId: string): Promise<OAuthGrantRecord | null> {
  if (!/^[A-Za-z0-9_-]{8,80}$/.test(grantId)) return null;
  const db = getPocketwiseDb();
  const snap = await db.collection("oauthRefreshTokens").doc(`grant_${grantId}`).get();
  if (!snap.exists) return null;
  const data = snap.data() as OAuthGrantRecord & { type?: string };
  if (data.type !== "grant") return null;
  if (data.revoked === true) return null;
  if (typeof data.expiresAtMillis !== "number" || data.expiresAtMillis < Date.now()) return null;
  return data;
}

export async function rotateRefreshToken(input: {
  rawRefreshToken: string;
  clientId: string;
  resource?: string;
}): Promise<
  | {
      ok: true;
      grantId: string;
      uid: string;
      clientId: string;
      clientName: string;
      scopes: PocketwiseScope[];
      resource: string;
      refreshToken: string;
    }
  | { ok: false; error: string }
> {
  if (!input.rawRefreshToken || !input.rawRefreshToken.startsWith("pw_rt_")) {
    return { ok: false, error: "Invalid refresh token." };
  }
  const db = getPocketwiseDb();
  const oldHash = sha256Hex(input.rawRefreshToken);
  const oldTokenRef = db.collection("oauthRefreshTokens").doc(`rt_${oldHash}`);
  const now = Date.now();
  const newRawRefresh = `pw_rt_${randomToken(36)}`;
  const newHash = sha256Hex(newRawRefresh);
  const newTokenRef = db.collection("oauthRefreshTokens").doc(`rt_${newHash}`);
  const newExpiresAt = now + REFRESH_TOKEN_TTL_SECONDS * 1000;

  return db.runTransaction(async (txn) => {
    const oldSnap = await txn.get(oldTokenRef);
    if (!oldSnap.exists) {
      return { ok: false as const, error: "Refresh token not found." };
    }
    const oldData = oldSnap.data() as {
      type?: string;
      grantId: string;
      uid: string;
      clientId: string;
      clientName: string;
      scopes: string[];
      resource: string;
      expiresAtMillis: number;
      revoked: boolean;
      used: boolean;
    };
    if (oldData.type !== "token") {
      return { ok: false as const, error: "Invalid refresh token." };
    }

    const grantRef = db.collection("oauthRefreshTokens").doc(`grant_${oldData.grantId}`);
    const grantSnap = await txn.get(grantRef);

    // Reuse detection: if an already-rotated token is presented, revoke the whole grant immediately
    if (oldData.used === true) {
      if (grantSnap.exists) {
        txn.update(grantRef, {
          revoked: true,
          revokedAtMillis: now,
          revocationReason: "refresh_token_reuse",
        });
      }
      txn.update(oldTokenRef, { revoked: true, revokedAtMillis: now });
      return { ok: false as const, error: "Refresh token reuse detected; grant revoked." };
    }

    if (oldData.revoked === true || !grantSnap.exists || grantSnap.data()?.revoked === true) {
      return { ok: false as const, error: "Refresh token has been revoked." };
    }

    if (oldData.expiresAtMillis < now) {
      return { ok: false as const, error: "Refresh token expired." };
    }

    if (oldData.clientId !== input.clientId) {
      return { ok: false as const, error: "Refresh token does not match client." };
    }

    if (input.resource && input.resource !== oldData.resource) {
      return { ok: false as const, error: "Requested resource does not match token grant." };
    }

    const scopes = parseScopes(oldData.scopes);
    txn.update(oldTokenRef, {
      used: true,
      usedAtMillis: now,
      replacedByHash: newHash,
    });
    txn.set(newTokenRef, {
      type: "token",
      tokenHash: newHash,
      grantId: oldData.grantId,
      uid: oldData.uid,
      clientId: oldData.clientId,
      clientName: oldData.clientName,
      scopes,
      resource: oldData.resource,
      createdAtMillis: now,
      expiresAtMillis: newExpiresAt,
      revoked: false,
      used: false,
      createdAt: FieldValue.serverTimestamp(),
    });
    txn.update(grantRef, {
      activeTokenHash: newHash,
      lastUsedAtMillis: now,
      expiresAtMillis: newExpiresAt,
    });

    return {
      ok: true as const,
      grantId: oldData.grantId,
      uid: oldData.uid,
      clientId: oldData.clientId,
      clientName: oldData.clientName,
      scopes,
      resource: oldData.resource,
      refreshToken: newRawRefresh,
    };
  });
}

export async function revokeOAuthGrant(uid: string, grantId: string): Promise<boolean> {
  if (!/^[A-Za-z0-9_-]{8,80}$/.test(grantId)) return false;
  const db = getPocketwiseDb();
  const grantRef = db.collection("oauthRefreshTokens").doc(`grant_${grantId}`);
  const now = Date.now();

  return db.runTransaction(async (txn) => {
    const snap = await txn.get(grantRef);
    if (!snap.exists) return false;
    const data = snap.data() as OAuthGrantRecord & { type?: string };
    if (data.type !== "grant" || data.uid !== uid) return false;
    if (data.revoked !== true) {
      txn.update(grantRef, {
        revoked: true,
        revokedAtMillis: now,
      });
    }
    if (data.activeTokenHash) {
      const rtRef = db.collection("oauthRefreshTokens").doc(`rt_${data.activeTokenHash}`);
      txn.set(rtRef, { revoked: true, revokedAtMillis: now }, { merge: true });
    }
    return true;
  });
}

export async function revokeByRefreshToken(rawRefreshToken: string, clientId?: string): Promise<boolean> {
  if (!rawRefreshToken.startsWith("pw_rt_")) return false;
  const db = getPocketwiseDb();
  const tokenHash = sha256Hex(rawRefreshToken);
  const tokenRef = db.collection("oauthRefreshTokens").doc(`rt_${tokenHash}`);
  const now = Date.now();

  return db.runTransaction(async (txn) => {
    const snap = await txn.get(tokenRef);
    if (!snap.exists) return false;
    const data = snap.data() as { grantId: string; clientId: string; type?: string };
    if (data.type !== "token") return false;
    if (clientId && data.clientId !== clientId) return false;

    const grantRef = db.collection("oauthRefreshTokens").doc(`grant_${data.grantId}`);
    txn.update(tokenRef, { revoked: true, revokedAtMillis: now });
    txn.set(grantRef, { revoked: true, revokedAtMillis: now }, { merge: true });
    return true;
  });
}

export async function listUserOAuthGrants(uid: string): Promise<OAuthGrantRecord[]> {
  const db = getPocketwiseDb();
  const now = Date.now();
  const snap = await db
    .collection("oauthRefreshTokens")
    .where("uid", "==", uid)
    .get();

  const grants: OAuthGrantRecord[] = [];
  for (const doc of snap.docs) {
    const data = doc.data() as OAuthGrantRecord & { type?: string };
    if (data.type !== "grant") continue;
    if (data.revoked === true) continue;
    if (typeof data.expiresAtMillis === "number" && data.expiresAtMillis < now) continue;
    grants.push({
      grantId: data.grantId,
      uid: data.uid,
      clientId: data.clientId,
      clientName: data.clientName,
      scopes: parseScopes(data.scopes),
      resource: data.resource,
      createdAtMillis: data.createdAtMillis,
      lastUsedAtMillis: data.lastUsedAtMillis ?? data.createdAtMillis,
      expiresAtMillis: data.expiresAtMillis,
      revoked: false,
    });
  }
  return grants.sort((a, b) => b.createdAtMillis - a.createdAtMillis);
}

export async function createPersonalAccessToken(input: {
  uid: string;
  name: string;
  scopes: PocketwiseScope[];
  expiresInDays: number;
}): Promise<{ token: PersonalAccessTokenRecord; plaintextToken: string }> {
  const db = getPocketwiseDb();
  const now = Date.now();
  const clampedDays = Math.min(365, Math.max(1, Math.floor(input.expiresInDays)));
  const expiresAtMillis = now + clampedDays * 24 * 60 * 60 * 1000;
  const tokenId = randomToken(9).replace(/[-_]/g, "a").slice(0, 12);
  const secret = randomToken(32);
  const plaintextToken = `pw_pat_${tokenId}_${secret}`;
  const tokenHash = sha256Hex(plaintextToken);
  const prefix = `pw_pat_${tokenId}_...`;

  const record: PersonalAccessTokenRecord = {
    tokenId,
    uid: input.uid,
    name: input.name.trim().slice(0, 60) || "Personal token",
    prefix,
    tokenHash,
    scopes: input.scopes,
    createdAtMillis: now,
    expiresAtMillis,
    revoked: false,
  };

  const userTokenRef = db.collection("users").doc(input.uid).collection("apiTokens").doc(tokenId);
  const indexRef = db.collection("oauthRefreshTokens").doc(`patidx_${tokenId}`);

  const batch = db.batch();
  batch.set(userTokenRef, {
    ...record,
    createdAt: FieldValue.serverTimestamp(),
  });
  batch.set(indexRef, {
    type: "pat_index",
    tokenId,
    uid: input.uid,
    tokenHash,
    expiresAtMillis,
    revoked: false,
    createdAtMillis: now,
  });
  await batch.commit();

  return { token: record, plaintextToken };
}

export async function verifyPersonalAccessToken(rawToken: string): Promise<{
  uid: string;
  tokenId: string;
  name: string;
  scopes: PocketwiseScope[];
} | null> {
  const match = /^pw_pat_([A-Za-z0-9]{12})_([A-Za-z0-9_-]{32,128})$/.exec(rawToken);
  if (!match) return null;
  const tokenId = match[1]!;
  const providedHash = sha256Hex(rawToken);

  const db = getPocketwiseDb();
  const indexSnap = await db.collection("oauthRefreshTokens").doc(`patidx_${tokenId}`).get();
  if (!indexSnap.exists) return null;
  const index = indexSnap.data() as {
    type?: string;
    uid?: string;
    tokenHash?: string;
    revoked?: boolean;
    expiresAtMillis?: number;
  };
  if (index.type !== "pat_index" || !index.uid || !index.tokenHash) return null;
  if (index.revoked === true) return null;
  if (typeof index.expiresAtMillis !== "number" || index.expiresAtMillis < Date.now()) return null;
  if (!safeEqual(providedHash, index.tokenHash)) return null;

  const userTokenRef = db.collection("users").doc(index.uid).collection("apiTokens").doc(tokenId);
  const tokenSnap = await userTokenRef.get();
  if (!tokenSnap.exists) return null;
  const tokenData = tokenSnap.data() as PersonalAccessTokenRecord;
  if (tokenData.revoked === true) return null;
  if (typeof tokenData.expiresAtMillis !== "number" || tokenData.expiresAtMillis < Date.now()) {
    return null;
  }
  if (!safeEqual(providedHash, tokenData.tokenHash)) return null;

  // Non-blocking lastUsedAt update
  void userTokenRef.update({ lastUsedAtMillis: Date.now() }).catch(() => {});

  return {
    uid: index.uid,
    tokenId,
    name: tokenData.name,
    scopes: parseScopes(tokenData.scopes),
  };
}

export async function listUserPersonalAccessTokens(
  uid: string
): Promise<Array<Omit<PersonalAccessTokenRecord, "tokenHash">>> {
  const db = getPocketwiseDb();
  const snap = await db.collection("users").doc(uid).collection("apiTokens").get();
  const tokens: Array<Omit<PersonalAccessTokenRecord, "tokenHash">> = [];
  for (const doc of snap.docs) {
    const data = doc.data() as PersonalAccessTokenRecord;
    tokens.push({
      tokenId: data.tokenId ?? doc.id,
      uid: data.uid ?? uid,
      name: data.name ?? "Personal token",
      prefix: data.prefix ?? `pw_pat_${doc.id}_...`,
      scopes: parseScopes(data.scopes),
      createdAtMillis: data.createdAtMillis ?? 0,
      expiresAtMillis: data.expiresAtMillis ?? 0,
      ...(typeof data.lastUsedAtMillis === "number" ? { lastUsedAtMillis: data.lastUsedAtMillis } : {}),
      revoked: data.revoked === true,
      ...(typeof data.revokedAtMillis === "number" ? { revokedAtMillis: data.revokedAtMillis } : {}),
    });
  }
  return tokens.sort((a, b) => b.createdAtMillis - a.createdAtMillis);
}

export async function revokePersonalAccessToken(uid: string, tokenId: string): Promise<boolean> {
  if (!/^[A-Za-z0-9]{12}$/.test(tokenId)) return false;
  const db = getPocketwiseDb();
  const tokenRef = db.collection("users").doc(uid).collection("apiTokens").doc(tokenId);
  const indexRef = db.collection("oauthRefreshTokens").doc(`patidx_${tokenId}`);
  const now = Date.now();

  return db.runTransaction(async (txn) => {
    const snap = await txn.get(tokenRef);
    if (!snap.exists) return false;
    txn.update(tokenRef, { revoked: true, revokedAtMillis: now });
    txn.set(indexRef, { revoked: true, revokedAtMillis: now }, { merge: true });
    return true;
  });
}

export async function revokePersonalAccessTokenByRaw(rawToken: string): Promise<boolean> {
  const match = /^pw_pat_([A-Za-z0-9]{12})_([A-Za-z0-9_-]{32,128})$/.exec(rawToken);
  if (!match) return false;
  const tokenId = match[1]!;
  const providedHash = sha256Hex(rawToken);
  const db = getPocketwiseDb();
  const indexRef = db.collection("oauthRefreshTokens").doc(`patidx_${tokenId}`);
  const indexSnap = await indexRef.get();
  if (!indexSnap.exists) return false;
  const index = indexSnap.data() as { uid?: string; tokenHash?: string; type?: string };
  if (index.type !== "pat_index" || !index.uid || !index.tokenHash) return false;
  if (!safeEqual(providedHash, index.tokenHash)) return false;
  return revokePersonalAccessToken(index.uid, tokenId);
}

export async function checkRateLimit(input: {
  bucketKey: string;
  limit: number;
  windowMs?: number;
}): Promise<{ allowed: boolean; remaining: number; resetAtMillis: number }> {
  const db = getPocketwiseDb();
  const windowMs = input.windowMs ?? 60_000;
  const now = Date.now();
  const bucketId = sha256Hex(`rl:${input.bucketKey}`).slice(0, 40);
  const ref = db.collection("mcpRateLimits").doc(bucketId);

  return db.runTransaction(async (txn) => {
    const snap = await txn.get(ref);
    if (!snap.exists) {
      const resetAtMillis = now + windowMs;
      txn.set(ref, {
        windowStartMillis: now,
        resetAtMillis,
        count: 1,
      });
      return { allowed: true, remaining: Math.max(0, input.limit - 1), resetAtMillis };
    }
    const data = snap.data() as { windowStartMillis?: number; resetAtMillis?: number; count?: number };
    const resetAt = typeof data.resetAtMillis === "number" ? data.resetAtMillis : 0;
    if (now >= resetAt) {
      const newReset = now + windowMs;
      txn.set(ref, {
        windowStartMillis: now,
        resetAtMillis: newReset,
        count: 1,
      });
      return { allowed: true, remaining: Math.max(0, input.limit - 1), resetAtMillis: newReset };
    }
    const current = typeof data.count === "number" ? data.count : 0;
    if (current >= input.limit) {
      return { allowed: false, remaining: 0, resetAtMillis: resetAt };
    }
    txn.update(ref, { count: current + 1 });
    return { allowed: true, remaining: Math.max(0, input.limit - (current + 1)), resetAtMillis: resetAt };
  });
}

export async function writeAuditLog(input: {
  uid: string;
  tool: string;
  authType: AuditAuthType;
  actorId: string;
  clientName: string;
  status: "success" | "denied" | "error";
  errorCode?: string;
}): Promise<void> {
  // Never store tokens, secrets, or financial payload values
  try {
    const db = getPocketwiseDb();
    await db.collection("mcpAuditLogs").add({
      uid: input.uid,
      tool: input.tool,
      authType: input.authType,
      actorId: input.actorId.slice(0, 80),
      clientName: input.clientName.slice(0, 80),
      status: input.status,
      ...(input.errorCode ? { errorCode: input.errorCode.slice(0, 60) } : {}),
      timestampMillis: Date.now(),
      createdAt: FieldValue.serverTimestamp(),
    });
  } catch {
    // Audit write failure should not leak internals
  }
}
