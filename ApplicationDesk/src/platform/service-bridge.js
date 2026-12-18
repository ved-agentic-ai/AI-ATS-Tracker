// ---------- service bridge: when the Application Desk Java service serves this page ----------
// The service marks the page with <meta name="appdesk-server">. The bridge then offers the same capabilities the
// Claude artifact runtime offers (db, user, sample), backed by the service's REST API: documents are stored in the
// service's database (PostgreSQL / RDS) and model calls go through the service, which uses the model connected
// there (for example the local Claude Code login). Nothing else in the app changes. Without the marker (Claude
// artifact, Vercel, a local file) this code does nothing.
(function installServiceBridge() {
  if (window.claude || !document.querySelector('meta[name="appdesk-server"]')) return;
  const errCode = s => (s === 401 || s === 403 ? "permission_denied" : s === 404 ? "not_found" : s === 413 ? "quota_exceeded" : s === 429 ? "resource_exhausted" : "unavailable");
  async function api(path, opt) {
    let res;
    try {
      // With Amazon Cognito sign-in the service uses a session cookie, so changes carry the CSRF token it set.
      const xsrf = (document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/) || [])[1];
      const headers = { "Content-Type": "application/json" };
      if (xsrf) headers["X-XSRF-TOKEN"] = decodeURIComponent(xsrf);
      res = await fetch(path, Object.assign({ credentials: "same-origin", headers }, opt || {}));
    } catch (e) { throw { code: e && e.name === "AbortError" ? "cancelled" : "network" }; }
    const isJson = (res.headers.get("content-type") || "").includes("json");
    const body = res.status === 204 ? null : isJson ? await res.json() : await res.text();
    // AI failures carry the same codes the app already understands (no_ai, bad_key, rate_limited, …); the app writes
    // its own message for those, so the service's text is passed on only for other errors.
    if (res.status === 401) { location.href = "/oauth2/authorization/cognito"; throw { code: "permission_denied" }; }
    if (!res.ok) throw body && body.code ? { code: String(body.code).toLowerCase(), reason: body.reason } : { code: errCode(res.status), message: body && body.detail };
    return body;
  }
  const db = {
    collection() {
      return {
        get: async () => ({ docs: (await api("/api/documents")).map(d => ({ id: d.id, data: () => d.data })) }),
        doc: id => ({
          set: data => api("/api/documents/" + encodeURIComponent(id), { method: "PUT", body: JSON.stringify(data) }),
          delete: () => api("/api/documents/" + encodeURIComponent(id), { method: "DELETE" })
        })
      };
    }
  };
  const user = { id: async () => (await api("/api/me")).id };
  const call = (input, json, o) => api("/api/ai/complete", {
    method: "POST", signal: o && o.signal,
    body: JSON.stringify({ promptId: window.__appdeskPromptId || null, json,
      input: typeof input === "string" ? [{ role: "user", content: input }] : input.map(m => ({ role: m.role, content: m.content })) })
  });
  const sample = async (input, o) => ({ text: (await call(input, false, o)).text });
  sample.json = async (prompt, o) => (await call(prompt, true, o)).json;

  // First visit with no model connected: offer the Claude login found on this computer (asks first, never silently).
  function ask(detect) {
    return new Promise(resolve => {
      const box = document.createElement("div");
      box.setAttribute("role", "dialog");
      box.setAttribute("aria-label", "Connect Claude Code");
      box.style.cssText = "position:fixed;right:20px;bottom:20px;z-index:9999;max-width:380px;background:#fff;color:#1f2630;border:1px solid #dde3e8;border-left:5px solid #4A9B9C;border-radius:12px;padding:16px 18px;box-shadow:0 12px 32px rgba(0,0,0,.18);font:14px/1.45 system-ui,sans-serif";
      const t = document.createElement("strong"); t.textContent = "Claude Code was found on this computer";
      const p = document.createElement("p"); p.style.margin = "6px 0 12px";
      p.textContent = "Connect Application Desk to the Claude account you are logged in with" + (detect.claudeCodeVersion ? " (" + detect.claudeCodeVersion + ")" : "") + "? No API key needed.";
      const yes = document.createElement("button"); yes.textContent = "Connect";
      yes.style.cssText = "background:#4A9B9C;color:#fff;border:0;border-radius:8px;padding:8px 14px;font:inherit;cursor:pointer;margin-right:8px";
      const no = document.createElement("button"); no.textContent = "Not now";
      no.style.cssText = "background:#fff;color:#2E3A4F;border:1px solid #dde3e8;border-radius:8px;padding:8px 14px;font:inherit;cursor:pointer";
      box.append(t, p, yes, no);
      document.body.append(box);
      yes.onclick = async () => {
        yes.disabled = true; yes.textContent = "Connecting…";
        try { const s = await api("/api/ai/connect", { method: "POST", body: JSON.stringify({ provider: "CLAUDE_CODE" }) }); window.__appdeskModel = s.description; box.remove(); resolve(true); }
        catch (e) { p.textContent = "Could not connect: " + (e.message || e.code) + ". Open the service console to use an API key."; yes.remove(); no.textContent = "Close"; }
      };
      no.onclick = () => { try { sessionStorage.setItem("appdesk-cc-dismissed", "1"); } catch (e) {} box.remove(); resolve(false); };
    });
  }
  const samplePromise = (async () => {
    try {
      const s = await api("/api/ai/status");
      if (s.connected) { window.__appdeskModel = s.description; return sample; }
      const d = await api("/api/ai/detect");
      let dismissed = false; try { dismissed = sessionStorage.getItem("appdesk-cc-dismissed") === "1"; } catch (e) {}
      if (d.claudeCodeInstalled && d.autoConnect !== "never" && !dismissed && await ask(d)) return sample;
    } catch (e) { /* service unreachable: the app shows "not connected" */ }
    return null;
  })();
  // Where the service keeps the data (F-STORE-02). Loaded before the app's storage starts, so the header can show
  // it from the first paint; refreshed after a switch.
  const loadStorage = () => api("/api/storage").then(s => (window.__appdeskStorage = s)).catch(() => (window.__appdeskStorage = null));
  const storageReady = loadStorage();
  window.__appdeskService = Object.freeze({
    detect: () => api("/api/ai/detect"),
    connect: provider => api("/api/ai/connect", { method: "POST", body: JSON.stringify({ provider }) }),
    refreshStorage: loadStorage,
    setStorage: (mode, restart) => api("/api/storage", { method: "PUT", body: JSON.stringify({ mode, restart: !!restart }) })
      .then(s => (window.__appdeskStorage = s)),
    // After a restart the service is briefly away; resolves when it answers again (or rejects after ~60 s).
    waitUntilBack: async () => {
      await new Promise(r => setTimeout(r, 1500));
      for (let i = 0; i < 60; i++) {
        try { await api("/api/storage"); return; } catch (e) { await new Promise(r => setTimeout(r, 1000)); }
      }
      throw { code: "unavailable" };
    }
  });
  window.__appdeskServer = true;
  window.claude = Object.freeze({
    use: name => name === "db" ? storageReady.then(() => db) : name === "user" ? Promise.resolve(user) : name === "sample" ? samplePromise : Promise.resolve(null)
  });
})();
