import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { escapeHtml, isClientIdMetadataUrl, isExactRedirectUriMatch, isPrivateOrBlockedHost, normalizeResourceUrl, normalizeScopesForDefaultConsent, sanitizeJsonForScriptTag, sha256Base64Url, validateRedirectUri, verifyPkceS256, } from "../lib/oauth-config.js";
describe("OAuth 2.1 config & security helpers", () => {
    it("validates PKCE S256 verifier and challenge", () => {
        const verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk";
        const challenge = sha256Base64Url(verifier);
        assert.equal(verifyPkceS256(verifier, challenge), true);
        assert.equal(verifyPkceS256("wrong_verifier_12345678901234567890123456789012", challenge), false);
        assert.equal(verifyPkceS256("short", challenge), false);
    });
    it("enforces strict https/localhost redirect URIs with exact matching", () => {
        assert.equal(validateRedirectUri("https://client.example.com/cb").ok, true);
        assert.equal(validateRedirectUri("http://localhost:8080/callback").ok, true);
        assert.equal(validateRedirectUri("http://127.0.0.1:3000/cb").ok, true);
        assert.equal(validateRedirectUri("http://evil.example.com/cb").ok, false);
        assert.equal(validateRedirectUri("https://client.example.com/*").ok, false);
        assert.equal(validateRedirectUri("https://client.example.com/cb#frag").ok, false);
        assert.equal(validateRedirectUri("javascript:alert(1)").ok, false);
        const allowed = ["https://client.example.com/oauth/callback"];
        assert.equal(isExactRedirectUriMatch("https://client.example.com/oauth/callback", allowed), true);
        assert.equal(isExactRedirectUriMatch("https://client.example.com/oauth/callback?x=1", allowed), false);
        assert.equal(isExactRedirectUriMatch("https://client.example.com/other", allowed), false);
    });
    it("normalizes RFC 8707 resource URLs and rejects invalid ones", () => {
        assert.equal(normalizeResourceUrl("https://pw.vercel.app/mcp/"), "https://pw.vercel.app/mcp");
        assert.equal(normalizeResourceUrl("http://localhost:3000/mcp"), "http://localhost:3000/mcp");
        assert.equal(normalizeResourceUrl("http://insecure.example.com/mcp"), null);
        assert.equal(normalizeResourceUrl("https://pw.vercel.app/mcp?foo=bar"), null);
        assert.equal(normalizeResourceUrl("https://pw.vercel.app/mcp#x"), null);
    });
    it("excludes pocketwise:danger from default consent scopes", () => {
        const def = normalizeScopesForDefaultConsent(undefined);
        assert.deepEqual(def.valid, ["pocketwise:read", "pocketwise:write"]);
        assert.equal(def.dangerRequested, false);
        assert.equal(def.invalid.length, 0);
        const withDanger = normalizeScopesForDefaultConsent("pocketwise:read pocketwise:danger");
        assert.equal(withDanger.dangerRequested, true);
        assert.equal(withDanger.valid.includes("pocketwise:danger"), true);
        const withInvalid = normalizeScopesForDefaultConsent("pocketwise:read admin:all");
        assert.deepEqual(withInvalid.invalid, ["admin:all"]);
    });
    it("blocks private/loopback hosts for SSRF-safe CIMD URLs", () => {
        assert.equal(isPrivateOrBlockedHost("localhost"), true);
        assert.equal(isPrivateOrBlockedHost("127.0.0.1"), true);
        assert.equal(isPrivateOrBlockedHost("169.254.169.254"), true);
        assert.equal(isPrivateOrBlockedHost("10.0.0.5"), true);
        assert.equal(isPrivateOrBlockedHost("192.168.1.10"), true);
        assert.equal(isPrivateOrBlockedHost("example.com"), false);
        assert.equal(isClientIdMetadataUrl("https://client.example.com/oauth-client.json"), true);
        assert.equal(isClientIdMetadataUrl("http://client.example.com/oauth-client.json"), false);
        assert.equal(isClientIdMetadataUrl("https://127.0.0.1/meta.json"), false);
        assert.equal(isClientIdMetadataUrl("https://169.254.169.254/latest/meta-data"), false);
        assert.equal(isClientIdMetadataUrl("https://client.example.com/"), false);
    });
    it("escapes HTML and script-tag JSON safely", () => {
        assert.equal(escapeHtml(`<script>alert("x")</script>`), "&lt;script&gt;alert(&quot;x&quot;)&lt;/script&gt;");
        const json = sanitizeJsonForScriptTag({ name: "</script><img src=x>" });
        assert.equal(json.includes("</script>"), false);
        assert.equal(json.includes("\\u003c/script\\u003e"), true);
    });
});
