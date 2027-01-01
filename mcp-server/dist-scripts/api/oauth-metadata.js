import { getMcpResourceUrl, getPublicBaseUrl, getQueryParam, sendJson, } from "../lib/http.js";
import { ALL_SCOPES } from "../lib/oauth-config.js";
export default function handler(req, res) {
    if (req.method !== "GET" && req.method !== "HEAD") {
        res.setHeader("Allow", "GET, HEAD");
        sendJson(res, 405, { error: "method_not_allowed" });
        return;
    }
    const baseUrl = getPublicBaseUrl(req);
    const mcpResource = getMcpResourceUrl(req);
    const kind = getQueryParam(req, "kind") ?? "";
    const urlPath = (req.url ?? "").split("?")[0] ?? "";
    const isProtectedResource = kind === "protected" || urlPath.includes("oauth-protected-resource");
    if (isProtectedResource) {
        // RFC 9728 OAuth 2.0 Protected Resource Metadata
        sendJson(res, 200, {
            resource: mcpResource,
            authorization_servers: [baseUrl],
            scopes_supported: [...ALL_SCOPES],
            bearer_methods_supported: ["header"],
            resource_name: "Pocketwise MCP Server",
            resource_documentation: `${baseUrl}/apps`,
        });
        return;
    }
    // RFC 8414 OAuth 2.0 Authorization Server Metadata
    sendJson(res, 200, {
        issuer: baseUrl,
        authorization_endpoint: `${baseUrl}/oauth/authorize`,
        token_endpoint: `${baseUrl}/oauth/token`,
        registration_endpoint: `${baseUrl}/oauth/register`,
        revocation_endpoint: `${baseUrl}/oauth/revoke`,
        response_types_supported: ["code"],
        response_modes_supported: ["query"],
        grant_types_supported: ["authorization_code", "refresh_token"],
        code_challenge_methods_supported: ["S256"],
        token_endpoint_auth_methods_supported: [
            "none",
            "client_secret_post",
            "client_secret_basic",
        ],
        revocation_endpoint_auth_methods_supported: [
            "none",
            "client_secret_post",
            "client_secret_basic",
        ],
        scopes_supported: [...ALL_SCOPES],
        client_id_metadata_document_supported: true,
        service_documentation: `${baseUrl}/apps`,
    });
}
