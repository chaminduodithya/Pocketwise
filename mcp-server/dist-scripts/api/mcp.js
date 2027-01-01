import { StreamableHTTPServerTransport } from "@modelcontextprotocol/sdk/server/streamableHttp.js";
import { getProtectedResourceMetadataUrl, sendJson, setSecurityHeaders, } from "../lib/http.js";
import { createPocketwiseMcpServer } from "../lib/pocketwise-mcp.js";
import { authenticateMcpRequest } from "../lib/tokens.js";
export default async function handler(req, res) {
    setSecurityHeaders(res);
    if (req.method === "OPTIONS") {
        res.statusCode = 204;
        res.setHeader("Allow", "POST, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type, Mcp-Session-Id");
        res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        res.end();
        return;
    }
    let authResult;
    try {
        authResult = await authenticateMcpRequest(req);
    }
    catch {
        sendJson(res, 500, {
            jsonrpc: "2.0",
            error: { code: -32603, message: "Server configuration error." },
            id: null,
        });
        return;
    }
    if (!authResult.ok) {
        const metadataUrl = getProtectedResourceMetadataUrl(req);
        const { status, error, message } = authResult.failure;
        if (status === 401) {
            res.setHeader("WWW-Authenticate", `Bearer realm="pocketwise-mcp", resource_metadata="${metadataUrl}", error="${error}"`);
        }
        else {
            res.setHeader("WWW-Authenticate", `Bearer realm="pocketwise-mcp", resource_metadata="${metadataUrl}", error="insufficient_scope"`);
        }
        sendJson(res, status, {
            jsonrpc: "2.0",
            error: {
                code: status === 401 ? -32001 : -32003,
                message,
            },
            id: null,
        });
        return;
    }
    if (req.method !== "POST") {
        res.setHeader("Allow", "POST, OPTIONS");
        sendJson(res, 405, {
            jsonrpc: "2.0",
            error: { code: -32000, message: "Method not allowed in stateless MCP mode." },
            id: null,
        });
        return;
    }
    const server = createPocketwiseMcpServer(authResult.context);
    const transport = new StreamableHTTPServerTransport({
        sessionIdGenerator: undefined,
    });
    res.on("close", () => {
        void transport.close();
        void server.close();
    });
    try {
        await server.connect(transport);
        await transport.handleRequest(req, res, req.body);
    }
    catch {
        if (!res.headersSent) {
            sendJson(res, 500, {
                jsonrpc: "2.0",
                error: { code: -32603, message: "Internal MCP server error." },
                id: null,
            });
        }
    }
}
