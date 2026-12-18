/**
 * MLM VPN Studio Server Control Plane (Cloudflare Worker / Edge Backend)
 * Syncs live VLESS WS + TLS Fragment + Xray REALITY + Aether MASQUE profiles,
 * Subscription-Userinfo headers, and health telemetry directly with MozaikKar MLM VPN Tab.
 */

const DEFAULT_STUDIO_ROUTE = "/mlmvpn";

function jsonResponse(data, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(data, null, 2), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Headers": "Authorization, Content-Type",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      ...extraHeaders,
    },
  });
}

function getConfiguredNodes(env) {
  const domain = env.VPN_DOMAIN || "edge.example.com";
  const cdnHost = env.VPN_CDN_HOST || domain;
  const uuid = env.VLESS_UUID || "11111111-2222-4333-8444-555555555555";
  const realityPubKey = env.REALITY_PUBLIC_KEY || "REPLACE_WITH_XRAY_REALITY_PBK";
  const realityShortId = env.REALITY_SHORT_ID || "a1b2c3d4";

  return [
    {
      id: "mae-edge-1",
      name: "MAE Adaptive Edge (WS + Fragment)",
      protocol: "VLESS",
      engine: "MAE_ADAPTIVE",
      host: cdnHost,
      port: 443,
      sni: domain,
      country: "DE",
      uri: `vless://${uuid}@${cdnHost}:443?encryption=none&security=tls&type=ws&host=${encodeURIComponent(domain)}&sni=${encodeURIComponent(domain)}&path=%2Fws%3Fed%3D2048&fp=chrome#MAE-Adaptive-DE`,
    },
    {
      id: "flux-racer-2",
      name: "FLUX Racer Fragment (NL)",
      protocol: "VLESS",
      engine: "FLUX_RACER",
      host: cdnHost,
      port: 8443,
      sni: domain,
      country: "NL",
      uri: `vless://${uuid}@${cdnHost}:8443?encryption=none&security=tls&type=ws&host=${encodeURIComponent(domain)}&sni=${encodeURIComponent(domain)}&path=%2Fflux#FLUX-Racer-NL`,
    },
    {
      id: "xray-reality-3",
      name: "Xray REALITY XTLS-Vision (FI)",
      protocol: "VLESS",
      engine: "XRAY_REALITY",
      host: domain,
      port: 443,
      sni: "www.google.com",
      country: "FI",
      uri: `vless://${uuid}@${domain}:443?encryption=none&flow=xtls-rprx-vision&security=reality&sni=www.google.com&fp=chrome&pbk=${encodeURIComponent(realityPubKey)}&sid=${encodeURIComponent(realityShortId)}&type=tcp#Xray-REALITY-FI`,
    },
    {
      id: "aether-masque-4",
      name: "Aether MASQUE H3",
      protocol: "MASQUE",
      engine: "AETHER_MASQUE",
      host: domain,
      port: 443,
      sni: domain,
      country: "TR",
      uri: `masque://mlm-aether@${domain}:443?sni=${encodeURIComponent(domain)}&alpn=h3#Aether-MASQUE-TR`,
    },
  ];
}

function isAuthorized(request, env) {
  const secret = (env.STUDIO_BEARER_TOKEN || "").trim();
  if (!secret) return true; // Open if operator has not set STUDIO_BEARER_TOKEN yet
  const authHeader = request.headers.get("Authorization") || "";
  return authHeader === `Bearer ${secret}`;
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return jsonResponse({ ok: true });
    }

    const url = new URL(request.url);
    const routePrefix = (env.STUDIO_ROUTE || DEFAULT_STUDIO_ROUTE).replace(/\/+$/, "");
    let path = url.pathname;
    if (path.startsWith(routePrefix)) {
      path = path.slice(routePrefix.length) || "/";
    }

    if (path === "/v1/health") {
      if (!isAuthorized(request, env)) {
        return jsonResponse({ ok: false, error: "Unauthorized" }, 401);
      }
      const nodes = getConfiguredNodes(env);
      return jsonResponse({
        ok: true,
        version: "mlm-studio-v3.0",
        nodeCount: nodes.length,
        message: "MLM Studio Control Plane Ready",
      });
    }

    if (path === "/v1/nodes") {
      if (!isAuthorized(request, env)) {
        return jsonResponse({ ok: false, error: "Unauthorized" }, 401);
      }
      return jsonResponse({
        ok: true,
        nodes: getConfiguredNodes(env),
      });
    }

    if (path.startsWith("/s/")) {
      const nodes = getConfiguredNodes(env);
      const rawText = nodes.map((n) => n.uri).join("\n");
      const base64Payload = btoa(unescape(encodeURIComponent(rawText)));
      const totalBytes = 100 * 1024 * 1024 * 1024;
      const usedDown = 4 * 1024 * 1024 * 1024;
      const expireTs = Math.floor(Date.now() / 1000) + 30 * 24 * 3600;
      return new Response(base64Payload, {
        status: 200,
        headers: {
          "Content-Type": "text/plain; charset=utf-8",
          "Access-Control-Allow-Origin": "*",
          "Subscription-Userinfo": `upload=536870912; download=${usedDown}; total=${totalBytes}; expire=${expireTs}`,
          "Profile-Update-Interval": "6",
        },
      });
    }

    if (path.startsWith("/p/")) {
      const nodes = getConfiguredNodes(env);
      const html = `<!doctype html>
<html lang="fa" dir="rtl"><head><meta charset="utf-8"><title>MLM VPN Status</title></head>
<body style="font-family:sans-serif;background:#0f172a;color:#e2e8f0;padding:24px;">
<h2>پنل اشتراک اختصاصی MLM VPN</h2>
<p>تعداد سرورهای فعال: ${nodes.length}</p>
<ul>${nodes.map((n) => `<li><strong>${n.name}</strong> (${n.protocol}:${n.port})</li>`).join("")}</ul>
</body></html>`;
      return new Response(html, { headers: { "Content-Type": "text/html; charset=utf-8" } });
    }

    return jsonResponse({ ok: false, error: "Not found", path }, 404);
  },
};
