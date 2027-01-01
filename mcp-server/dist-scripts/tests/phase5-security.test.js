import assert from "node:assert/strict";
import { describe, it, beforeEach, afterEach } from "node:test";
import { Client } from "@modelcontextprotocol/sdk/client/index.js";
import { InMemoryTransport } from "@modelcontextprotocol/sdk/inMemory.js";
import { jwtVerify } from "jose";
import healthHandler from "../api/health.js";
import metadataHandler from "../api/oauth-metadata.js";
import { createPocketwiseMcpServer } from "../lib/pocketwise-mcp.js";
import { authenticateMcpRequest, hasScope, signAccessToken } from "../lib/tokens.js";
import { renderConnectedAppsPortal, renderConsentPage } from "../lib/web-pages.js";
const TEST_SECRET = "phase5_test_secret_at_least_32_characters_long_12345";
const TEST_BASE_URL = "https://pocketwise-test.vercel.app";
const TEST_RESOURCE = `${TEST_BASE_URL}/mcp`;
function createMockRequest(headers, url = "/mcp", method = "GET") {
    return {
        headers,
        url,
        method,
        socket: { remoteAddress: "127.0.0.1" },
    };
}
function createMockResponse() {
    let status = 200;
    const hdrs = {};
    let chunks = "";
    const res = {
        get statusCode() {
            return status;
        },
        set statusCode(val) {
            status = val;
        },
        setHeader(k, v) {
            hdrs[k.toLowerCase()] = Array.isArray(v) ? v.join(", ") : String(v);
        },
        getHeader(k) {
            return hdrs[k.toLowerCase()];
        },
        end(data) {
            if (data)
                chunks += typeof data === "string" ? data : data.toString("utf8");
        },
    };
    return {
        res,
        statusCode: () => status,
        headers: () => hdrs,
        body: () => chunks,
    };
}
describe("Phase 5 automated security & readiness checks", () => {
    const savedEnv = { ...process.env };
    beforeEach(() => {
        process.env.FIRESTORE_DATABASE_ID = "test-db";
        process.env.OAUTH_JWT_SECRET = TEST_SECRET;
        process.env.PUBLIC_BASE_URL = TEST_BASE_URL;
        delete process.env.MCP_API_TOKEN;
        delete process.env.ALLOWED_USER_UID;
        delete process.env.FIREBASE_WEB_API_KEY;
        delete process.env.FIREBASE_WEB_AUTH_DOMAIN;
        delete process.env.FIREBASE_PROJECT_ID;
    });
    afterEach(() => {
        for (const key of Object.keys(process.env)) {
            if (!(key in savedEnv))
                delete process.env[key];
        }
        Object.assign(process.env, savedEnv);
    });
    it("health reports legacyTokenConfigured accurately before and after removal", () => {
        // After legacy removal
        const after = createMockResponse();
        healthHandler(createMockRequest({}, "/health"), after.res);
        assert.equal(after.statusCode(), 200);
        const afterJson = JSON.parse(after.body());
        assert.equal(afterJson.oauthConfigured, true);
        assert.equal(afterJson.legacyTokenConfigured, false);
        assert.equal(afterJson.webAuthConfigured, false);
        // Before legacy removal
        process.env.MCP_API_TOKEN = "legacy-secret-token";
        process.env.ALLOWED_USER_UID = "user-a-uid";
        const before = createMockResponse();
        healthHandler(createMockRequest({}, "/health"), before.res);
        const beforeJson = JSON.parse(before.body());
        assert.equal(beforeJson.legacyTokenConfigured, true);
    });
    it("serves RFC 9728 protected-resource and RFC 8414 authorization-server metadata", () => {
        const pr = createMockResponse();
        metadataHandler(createMockRequest({ host: "pocketwise-test.vercel.app" }, "/.well-known/oauth-protected-resource?kind=protected"), pr.res);
        assert.equal(pr.statusCode(), 200);
        const prJson = JSON.parse(pr.body());
        assert.equal(prJson.resource, TEST_RESOURCE);
        assert.deepEqual(prJson.authorization_servers, [TEST_BASE_URL]);
        assert.deepEqual(prJson.bearer_methods_supported, ["header"]);
        const as = createMockResponse();
        metadataHandler(createMockRequest({ host: "pocketwise-test.vercel.app" }, "/.well-known/oauth-authorization-server?kind=authorization"), as.res);
        assert.equal(as.statusCode(), 200);
        const asJson = JSON.parse(as.body());
        assert.equal(asJson.issuer, TEST_BASE_URL);
        assert.deepEqual(asJson.code_challenge_methods_supported, ["S256"]);
        assert.equal(asJson.client_id_metadata_document_supported, true);
        assert.equal(asJson.authorization_endpoint, `${TEST_BASE_URL}/oauth/authorize`);
        assert.equal(asJson.token_endpoint, `${TEST_BASE_URL}/oauth/token`);
        assert.equal(asJson.registration_endpoint, `${TEST_BASE_URL}/oauth/register`);
        assert.equal(asJson.revocation_endpoint, `${TEST_BASE_URL}/oauth/revoke`);
    });
    it("signs audience-bound JWT access tokens and rejects wrong audience or issuer", async () => {
        const { accessToken, expiresIn } = await signAccessToken({
            uid: "uid_alice",
            grantId: "gr_1234567890",
            clientId: "pw_cli_test",
            clientName: "Claude",
            scopes: ["pocketwise:read", "pocketwise:write"],
            issuer: TEST_BASE_URL,
            resource: TEST_RESOURCE,
        });
        assert.equal(expiresIn, 3600);
        const verified = await jwtVerify(accessToken, new TextEncoder().encode(TEST_SECRET), {
            algorithms: ["HS256"],
            issuer: TEST_BASE_URL,
            audience: TEST_RESOURCE,
        });
        assert.equal(verified.payload.sub, "uid_alice");
        assert.equal(verified.payload.jti, "gr_1234567890");
        assert.equal(verified.payload.scope, "pocketwise:read pocketwise:write");
        await assert.rejects(() => jwtVerify(accessToken, new TextEncoder().encode(TEST_SECRET), {
            algorithms: ["HS256"],
            issuer: TEST_BASE_URL,
            audience: "https://other-server.example.com/mcp",
        }));
        const wrongAudToken = await signAccessToken({
            uid: "uid_alice",
            grantId: "gr_1234567890",
            clientId: "pw_cli_test",
            clientName: "Claude",
            scopes: ["pocketwise:read"],
            issuer: TEST_BASE_URL,
            resource: "https://evil.example.com/mcp",
        });
        const rejected = await authenticateMcpRequest(createMockRequest({
            authorization: `Bearer ${wrongAudToken.accessToken}`,
        }));
        assert.equal(rejected.ok, false);
        if (!rejected.ok) {
            assert.equal(rejected.failure.status, 401);
        }
    });
    it("rejects missing auth and old legacy token once MCP_API_TOKEN is removed", async () => {
        const missing = await authenticateMcpRequest(createMockRequest({}));
        assert.equal(missing.ok, false);
        if (!missing.ok)
            assert.equal(missing.failure.status, 401);
        const oldTokenAttempt = await authenticateMcpRequest(createMockRequest({ authorization: "Bearer old-shared-secret" }));
        assert.equal(oldTokenAttempt.ok, false);
        if (!oldTokenAttempt.ok)
            assert.equal(oldTokenAttempt.failure.status, 401);
        // When legacy vars are still set, legacy token maps strictly to ALLOWED_USER_UID
        process.env.MCP_API_TOKEN = "old-shared-secret";
        process.env.ALLOWED_USER_UID = "uid_owner";
        const allowed = await authenticateMcpRequest(createMockRequest({ authorization: "Bearer old-shared-secret" }));
        assert.equal(allowed.ok, true);
        if (allowed.ok) {
            assert.equal(allowed.context.uid, "uid_owner");
            assert.equal(allowed.context.authType, "legacy_shared_token");
        }
    });
    it("leaves pocketwise:danger unchecked by default on consent and PAT creation pages and escapes XSS", () => {
        const consentHtml = renderConsentPage({
            clientId: "pw_cli_abc",
            clientName: `<script>alert("xss")</script>`,
            clientSource: "dcr",
            clientUri: `https://client.example.com/?a=1&b="2"`,
            redirectUri: "https://client.example.com/cb",
            resource: TEST_RESOURCE,
            codeChallenge: "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk",
            requestedScopes: ["pocketwise:read", "pocketwise:write", "pocketwise:danger"],
            dangerRequested: true,
            firebaseConfig: null,
        });
        assert.equal(consentHtml.includes(`<script>alert("xss")</script>`), false);
        assert.equal(consentHtml.includes("&lt;script&gt;alert(&quot;xss&quot;)&lt;/script&gt;"), true);
        assert.match(consentHtml, /value="pocketwise:read"\s+checked/);
        assert.match(consentHtml, /value="pocketwise:write"\s+checked/);
        // pocketwise:danger must NOT have checked attribute
        assert.doesNotMatch(consentHtml, /value="pocketwise:danger"\s+checked/);
        const portalHtml = renderConnectedAppsPortal(null);
        assert.match(portalHtml, /value="pocketwise:read"\s+checked/);
        assert.match(portalHtml, /value="pocketwise:write"\s+checked/);
        assert.doesNotMatch(portalHtml, /value="pocketwise:danger"\s+checked/);
    });
    it("enforces pocketwise:danger on reset_all_data via MCP server and rejects read+write token", async () => {
        assert.equal(hasScope({
            uid: "uid_alice",
            scopes: ["pocketwise:read", "pocketwise:write"],
            authType: "pat",
            actorId: "pat_1",
            clientName: "Alice PAT",
        }, "pocketwise:danger"), false);
        const server = createPocketwiseMcpServer({
            uid: "uid_alice",
            scopes: ["pocketwise:read", "pocketwise:write"],
            authType: "pat",
            actorId: "pat_1",
            clientName: "Alice PAT",
        });
        const client = new Client({ name: "phase5-test-client", version: "1.0.0" });
        const [clientTransport, serverTransport] = InMemoryTransport.createLinkedPair();
        await Promise.all([server.connect(serverTransport), client.connect(clientTransport)]);
        try {
            const result = await client.callTool({
                name: "reset_all_data",
                arguments: { confirm: true },
            });
            assert.equal(result.isError, true);
            const text = result.content[0]?.text ?? "";
            assert.match(text, /insufficient_scope/i);
            assert.match(text, /pocketwise:danger/);
        }
        finally {
            await Promise.all([client.close(), server.close()]);
        }
    });
});
