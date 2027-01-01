import type { IncomingMessage, ServerResponse } from "node:http";
import { getConfig } from "../lib/firebase.js";
import { sendJson } from "../lib/http.js";

export default function handler(_req: IncomingMessage, res: ServerResponse): void {
  try {
    const cfg = getConfig();
    const oauthConfigured = cfg.oauthJwtSecret.length >= 32;
    const legacyTokenConfigured = Boolean(cfg.apiToken && cfg.allowedUserUid);
    const webAuthConfigured = cfg.firebaseWebConfig !== null;
    sendJson(res, 200, {
      status: "ok",
      service: "pocketwise-mcp",
      version: "2.0.0",
      oauthConfigured,
      webAuthConfigured,
      legacyTokenConfigured,
      timestamp: new Date().toISOString(),
    });
  } catch (err) {
    sendJson(res, 500, {
      status: "error",
      error: err instanceof Error ? err.message : "Configuration error.",
    });
  }
}
