// =====================================================================
// Settings: AI connection, backups, self-hosting
// =====================================================================
async function downloadBackup() {
  const docs = await IDB.all().catch(() => ({}));
  docs.master = S.master; docs.prefs = S.prefs; docs.history = S.history;
  S.jobs.forEach(j => { docs[j.id] = j; }); S.projects.forEach(p => { docs[p.id] = p; });
  Object.keys(docs).forEach(k => { if (k.startsWith("job-") && !S.jobs.some(j => j.id === k)) delete docs[k]; if (k.startsWith("pf-") && !S.projects.some(p => p.id === k)) delete docs[k]; });
  const stamp = new Date(); const d = stamp.getFullYear() + "-" + String(stamp.getMonth() + 1).padStart(2, "0") + "-" + String(stamp.getDate()).padStart(2, "0");
  await saveFile("application-desk-backup-" + d + ".json", new Blob([JSON.stringify({ app: "application-desk", version: 2, exportedAt: stamp.toISOString(), docs }, null, 1)], { type: "application/json" }));
}
async function restoreBackup(file) {
  let b; try { b = JSON.parse(await file.text()); } catch (e) { toast("That file isn’t a valid backup."); return; }
  const docs = b && b.docs; if (!docs || typeof docs !== "object") { toast("That file isn’t an Application Desk backup."); return; }
  let n = 0;
  Object.entries(docs).forEach(([id, v]) => { if (!/^(master|prefs|history|job-[\w-]+|pf-[\w.-]+)$/.test(id) || !v || typeof v !== "object") return; Store.write(id, v); n++; });
  applyDocs(docs, true); render(); toast(`Restored ${n} items from the backup.`);
}
function connectPanel() {
  const c = AI.cfg, prov = AI.provider, P = PROVIDERS[prov];
  const draft = S.ui.conn || (S.ui.conn = { provider: prov, key: c.key || "", model: c.model || (prov === "anthropic" ? P.models[0] : ""), baseUrl: c.baseUrl || "" });
  const DP = PROVIDERS[draft.provider];
  const box = h("div", { class: "panel stack", id: "connect" },
    h("h2", { class: "h-ic", style: "margin:0" }, icon("key", 20), "AI model connection"),
    h("p", { style: "margin:0" }, h("span", { class: "dot " + (AI.ready() ? "" : "err"), style: "display:inline-block;margin-right:8px" }), "Now using: ", h("strong", { text: AI.label() })));
  if (window.__appdeskServer) {
    append(box, [
      h("p", { class: "muted small", style: "margin:0", text: "This page is served by the Application Desk service. Your documents are saved in the service’s database, and AI requests go through the model connected there (for example your Claude Code login, or an API key kept on the server)." }),
      h("div", { class: "actions" },
        h("button", { class: "btn", disabled: !AI.sample, onclick: async () => {
          S.ui.testMsg = { tone: "busy", text: "Testing…" }; render();
          try { const t = await AIService.text("connection.test", renderPrompt("connection.test"), {}); S.ui.testMsg = { tone: "ok", text: "Connected: " + t.trim().slice(0, 60) }; toast("Connected: " + t.trim().slice(0, 30)); }
          catch (e) { S.ui.testMsg = { tone: "err", text: claudeErr(e) || "Cancelled" }; }
          render(); } }, "Test connection"),
        h("a", { class: "btn", href: "/console.html", target: "_blank", rel: "noopener" }, "Open the service console"),
        h("span", { class: "muted small", text: "Connect Claude Code or a server-side API key, see AI traces and the RAG evaluation there." }))]);
    if (S.ui.testMsg) box.append(h("p", { class: "small test-result", role: "status", style: "margin:0;white-space:pre-wrap" },
      h("span", { class: "dot " + (S.ui.testMsg.tone === "err" ? "err" : S.ui.testMsg.tone === "busy" ? "busy" : ""), style: "display:inline-block;margin-right:8px" }),
      h("span", { text: S.ui.testMsg.text })));
    if (AI.sample) return box; // the service's model is in use; the fields below are for a key kept in this browser instead
    box.append(claudeCodeConnect());
  }
  if (AI.framed) {
    append(box, [
      h("p", { class: "muted small", style: "margin:0", text: "Here inside claude.ai the app always runs on your Claude account. Claude’s viewer blocks this page from contacting any other AI service, so a key typed here could never be used." }),
      h("div", { class: "keybox" },
        h("strong", { text: "Use your own API key (Claude API, OpenAI, Gemini, OpenRouter or a local model)" }),
        h("p", { class: "small", style: "margin:4px 0 10px", text: "Download the app and open it in any browser or put it on Vercel. These same fields are active there:" }),
        h("div", { class: "grid2" },
          h("label", { class: "field" }, "Provider", h("select", { disabled: true }, Object.values(PROVIDERS).map(v => h("option", { text: v.name })))),
          h("label", { class: "field" }, "Model", h("input", { type: "text", disabled: true, placeholder: "e.g. claude-sonnet-5-5" }))),
        h("label", { class: "field", style: "margin-top:10px" }, "API key", h("input", { type: "password", disabled: true, placeholder: "Paste your API key (in the downloaded app)" })),
        h("div", { class: "actions", style: "margin-top:12px" },
          h("button", { class: "btn primary", disabled: !APP_SOURCE, onclick: () => saveFile("index.html", new Blob([APP_SOURCE], { type: "text/html" })) }, "Download the app (index.html)"),
          h("span", { class: "muted small", text: "Then: open it → Settings → choose provider, paste key, Save, Test connection. Move your data with Download full backup / Restore." })))]);
    return box;
  }
  const keyIn = h("input", { type: "password", value: draft.key, autocomplete: "off", placeholder: DP.needsKey ? "Paste your API key" : "Optional", oninput: e => { draft.key = e.target.value; } });
  const modelIn = h("input", { type: "text", value: draft.model, list: "model-list", placeholder: draft.provider === "anthropic" ? "claude-sonnet-5-5" : "Model name from your provider", oninput: e => { draft.model = e.target.value; } });
  append(box, [
    h("p", { class: "muted small", style: "margin:0", text: "Don’t have Claude? Use any of these with your own API key. The key is stored only in this browser and sent only to the provider you choose." }),
    h("label", { class: "field" }, "Provider", h("select", { onchange: e => { draft.provider = e.target.value; draft.model = e.target.value === "anthropic" ? PROVIDERS.anthropic.models[0] : ""; renderView(); } },
      Object.entries(PROVIDERS).map(([k, v]) => { const o = h("option", { value: k, text: v.name }); if (k === draft.provider) o.selected = true; return o; }))),
    draft.provider === "custom" ? h("label", { class: "field" }, "Base URL", h("input", { type: "url", value: draft.baseUrl, placeholder: "e.g. http://localhost:11434/v1 for Ollama", oninput: e => { draft.baseUrl = e.target.value; } })) : null,
    h("div", { class: "grid2" }, h("label", { class: "field" }, "API key", keyIn), h("label", { class: "field" }, "Model", modelIn)),
    h("datalist", { id: "model-list" }, DP.models.map(m => h("option", { value: m }))),
    DP.keyUrl ? h("p", { class: "muted small", style: "margin:0" }, "Get a key at ", h("a", { href: "https://" + DP.keyUrl, target: "_blank", rel: "noopener noreferrer", text: DP.keyUrl }), draft.provider === "anthropic" ? "." : ". Type the exact model name your provider lists.") : h("p", { class: "muted small", style: "margin:0", text: "Ollama must allow this page’s address: start it with OLLAMA_ORIGINS=* ." }),
    h("div", { class: "actions" },
      h("button", { class: "btn primary", onclick: () => {
        if (DP.needsKey && !draft.key.trim()) { toast("Paste your API key first."); return; }
        if (draft.provider !== "anthropic" && !draft.model.trim()) { toast("Type the model name."); return; }
        Object.assign(AI.cfg, { provider: draft.provider, key: draft.key.trim(), model: draft.model.trim(), baseUrl: draft.baseUrl.trim() }); AI.saveCfg(); render(); toast("Saved in this browser. Use Test connection to check it.");
      } }, "Save"),
      h("button", { class: "btn", disabled: !AI.ready(), onclick: async () => { toast("Testing…"); try { const t = await AIService.text("connection.test", renderPrompt("connection.test"), {}); toast("Connected: " + t.trim().slice(0, 30)); } catch (e) { toast(claudeErr(e) || "Test stopped."); } } }, "Test connection"),
      AI.cfg.key ? h("button", { class: "btn danger", onclick: () => { AI.cfg.key = ""; AI.saveCfg(); S.ui.conn = null; render(); toast("Key removed from this browser."); } }, "Remove key") : null)]);
  return box;
}
function viewSettings(main) {
  main.append(h("div", { class: "page-head" }, h("div", null, h("h1", { text: "Settings" }), h("div", { class: "sub", text: "How Claude is connected, where your data lives, and how to keep your own copy." }))));
  main.append(themePanel());
  main.append(connectPanel());
  main.append(aiActivityPanel());
  const si = storageInfo();
  const storeTxt = window.__appdeskServer ? (si.detail || si.title) : Store.mode === "cloud" ? "Saved to your Claude account, with a full copy in this browser." : Store.mode === "local" ? "Saved in this browser (IndexedDB). Download backups regularly." : "Not saved.";
  main.append(h("div", { class: "panel stack", id: "storage-card" },
    h("h2", { class: "h-ic", style: "margin:0" }, icon("database", 20), "Storage: where your data lives"),
    h("p", { style: "margin:0" }, h("span", { class: "tb-store " + si.tone, style: "cursor:default;margin-right:8px;max-width:none;white-space:nowrap" }, icon("database", 14), h("span", { text: si.text })), h("span", { text: storeTxt })),
    window.__appdeskServer ? storageChooser() : null,
    h("p", { class: "muted small", style: "margin:0", text: `${S.jobs.length} applications, ${S.projects.length} projects, ${S.jobs.reduce((a, j) => a + (j.replies || []).length, 0)} messages, ${S.jobs.reduce((a, j) => a + (j.chat || []).length, 0) + S.history.messages.length} chat messages.` }),
    h("div", { class: "actions" },
      h("input", { type: "file", id: "restore-file", class: "sr", accept: ".json", onchange: e => { const f = e.target.files && e.target.files[0]; e.target.value = ""; if (f) restoreBackup(f); } }),
      h("button", { class: "btn primary", onclick: downloadBackup }, ibtn("shield", "Download full backup")),
      h("button", { class: "btn", onclick: () => $("#restore-file").click() }, ibtn("upload", "Restore from backup"))),
    h("p", { class: "muted small", style: "margin:0", text: "A backup holds everything: master CV, applications, CVs, letters, fit checks, replies, chats and projects. Restoring merges it into what’s here; the self-hosted app restores the same file." })));
  main.append(h("div", { class: "panel stack" },
    h("h2", { class: "h-ic", style: "margin:0" }, icon("send", 20), "Run it anywhere"),
    h("p", { style: "margin:0", text: "This app is one HTML file with no server. Put index.html on Vercel, Netlify, GitHub Pages or any web host (or just open it from your computer), add an API key here, and restore your backup. Anyone you give it to uses their own key and keeps their own data in their browser." })));
}


// F-AI-03: connect the Claude Code login of the computer running the service (no API key). Shows what was found,
// so "not connected" always comes with a reason and a next step.
function claudeCodeConnect() {
  const msg = S.ui.ccMsg;
  const run = async () => {
    S.ui.ccMsg = { tone: "busy", text: "Looking for Claude Code on this computer…" }; render();
    try {
      const d = await window.__appdeskService.detect();
      if (!d.claudeCodeInstalled) {
        S.ui.ccMsg = { tone: "err", text: d.claudeCodePath
          ? "Found " + d.claudeCodePath + " but it did not answer `claude --version`. Open a terminal, run `claude` once and log in, then try again."
          : "Claude Code was not found. Install it (claude.ai/code), run `claude` once in a terminal to log in, then restart the service. If it is installed somewhere unusual, start the service with CLAUDE_CODE_PATH set to the full path of claude.exe or claude.cmd." };
        render(); return;
      }
      S.ui.ccMsg = { tone: "busy", text: "Found Claude Code " + (d.claudeCodeVersion || "") + (d.claudeCodePath ? " at " + d.claudeCodePath : "") + ". Connecting…" }; render();
      await window.__appdeskService.connect("CLAUDE_CODE");
      try { sessionStorage.removeItem("appdesk-cc-dismissed"); } catch (e) {}
      toast("Connected to Claude Code");
      location.reload(); // the page picks up the service's model on load
    } catch (e) {
      S.ui.ccMsg = { tone: "err", text: "Could not connect: " + (e && (e.message || e.code) || "unknown error") + ". If you are not logged in, run `claude` once in a terminal." };
      render();
    }
  };
  return h("div", { class: "cc-connect stack", style: "gap:8px" },
    h("div", { class: "actions" },
      h("button", { class: "btn primary", onclick: run, disabled: msg && msg.tone === "busy" }, ibtn("sparkle", "Connect Claude Code (your Claude login)")),
      h("span", { class: "muted small", text: "Uses the Claude account you are logged in with in the Claude Code CLI on this computer. No API key needed." })),
    msg ? h("p", { class: "small", role: "status", style: "margin:0" }, h("span", { class: "dot " + (msg.tone === "err" ? "err" : msg.tone === "busy" ? "busy" : ""), style: "display:inline-block;margin-right:8px" }), h("span", { text: msg.text })) : null);
}

// F-STORE-02: choose where the Application Desk service keeps data (permanent file or temporary memory).
// The choice applies when the service starts, so "Switch" saves it and restarts the service, then reloads the page.
function storageChooser() {
  const st = window.__appdeskStorage;
  if (!st) return h("p", { class: "muted small", style: "margin:0", text: "The service did not say where it stores data." });
  if (!st.changeable) {
    return h("p", { class: "muted small", style: "margin:0", text: st.active === "external"
      ? "Set by the server configuration (" + st.location + "). Permanent; it can’t be switched from here."
      : "Set by the server configuration; it can’t be switched from here." });
  }
  const opts = [
    { mode: "file", title: "On this computer (permanent)", note: "A database file in " + st.location + ". Your applications, replies and CVs are kept when the service restarts." },
    { mode: "memory", title: "Temporary (cleared on restart)", note: "Kept in memory only. Everything is gone when the service stops. For demos and trying things out." }
  ];
  const choose = async mode => {
    if (mode === st.active && !st.restartRequired) return;
    const leavingMemory = st.active === "memory";
    const msg = (mode === "file" ? "Switch to permanent storage on this computer?" : "Switch to temporary storage? Data will be cleared whenever the service restarts.") +
      "\n\nThe service restarts now (about 10–20 seconds) and this page reloads." +
      (leavingMemory ? "\n\nWhat you have in temporary storage now is not moved. To keep it, press Cancel, use “Download full backup” below, switch, then “Restore from backup”." : "\n\nData saved in the other storage stays there and comes back if you switch back.");
    if (!confirm(msg)) return;
    try {
      const s2 = await window.__appdeskService.setStorage(mode, true);
      if (!s2.restartRequired) { render(); return; }
      toast("Restarting the service…");
      await window.__appdeskService.waitUntilBack();
      location.reload();
    } catch (e) { toast("Could not switch storage" + (e && e.message ? ": " + e.message : "")); window.__appdeskService.refreshStorage().then(render); }
  };
  return h("div", null,
    h("div", { class: "store-opts", role: "radiogroup", "aria-label": "Storage" },
      opts.map(o => h("button", { class: "store-opt", role: "radio", "aria-checked": String(st.selected === o.mode), "data-mode": o.mode, onclick: () => choose(o.mode) },
        icon(o.mode === "file" ? "database" : "gauge", 20),
        h("span", null, h("strong", null, o.title, st.active === o.mode ? h("span", { class: "store-tag", text: "in use" }) : null), h("span", { class: "muted", text: o.note }))))),
    st.restartRequired ? h("p", { class: "muted small", style: "margin:0" }, "Your choice applies after the service restarts. ",
      h("button", { class: "btn small", onclick: () => choose(st.selected) }, "Restart now")) : null);
}

// Observability: the last model calls made in this session (prompt id@version, time, size, contract issues)
function aiActivityPanel() {
  const rows = AI_TRACE.slice(-12).reverse();
  return h("details", { class: "panel stack ai-activity" },
    h("summary", { class: "h-ic" }, icon("gauge", 18), h("span", { text: "AI activity in this session (" + AI_TRACE.length + ")" })),
    rows.length ? h("table", { class: "trace" },
      h("thead", null, h("tr", null, ...["Prompt", "When", "Time", "Prompt size", "Result"].map(t => h("th", { text: t })))),
      h("tbody", null, ...rows.map(r => h("tr", null,
        h("td", { text: r.id + "@" + (r.version || "?") }),
        h("td", { text: new Date(r.at).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit", second: "2-digit" }) }),
        h("td", { text: (r.ms / 1000).toFixed(1) + " s" }),
        h("td", { text: r.chars.toLocaleString("en-GB") + " chars" }),
        r.ok ? h("td", { class: r.issues.length ? "warn" : "ok", title: (r.issues || []).join("\n"), text: r.issues.length ? r.issues.length + " contract issue(s)" : "OK" })
          : h("td", { class: "err", title: r.reason || r.error }, h("div", { text: r.error }), r.reason ? h("div", { class: "trace-reason", text: r.reason }) : null))))) :
      h("p", { class: "muted small", style: "margin:0", text: "No calls yet. Each CV, letter, fit check, reply and chat answer is listed here with its prompt version." }),
    h("p", { class: "muted small", style: "margin:0", text: "Kept only in this browser tab. Prompt texts live in prompts/*.md; output contracts in specs/schemas/ai." }));
}
