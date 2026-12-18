// ---------- AI connection: Claude account (inside claude.ai) or your own API key (self-hosted) ----------
const AI_KEY = "application-desk-ai";
const PROVIDERS = {
  anthropic: { name: "Anthropic (Claude API)", base: "https://api.anthropic.com/v1", keyUrl: "console.anthropic.com", models: ["claude-sonnet-5-5", "claude-opus-5-5", "claude-haiku-5-5"], needsKey: true },
  openai: { name: "OpenAI", base: "https://api.openai.com/v1", keyUrl: "platform.openai.com/api-keys", models: [], needsKey: true },
  gemini: { name: "Google Gemini", base: "https://generativelanguage.googleapis.com/v1beta/openai", keyUrl: "aistudio.google.com/apikey", models: [], needsKey: true },
  openrouter: { name: "OpenRouter (many models)", base: "https://openrouter.ai/api/v1", keyUrl: "openrouter.ai/keys", models: [], needsKey: true },
  custom: { name: "Other OpenAI-compatible (Ollama, Groq, LM Studio…)", base: "", keyUrl: "", models: [], needsKey: false }
};
const MODELS = PROVIDERS.anthropic.models.map(m => [m, m]);
const AI = {
  sample: null, framed: false,
  cfg: (() => { try { return JSON.parse(localStorage.getItem(AI_KEY) || "{}") || {}; } catch (e) { return {}; } })(),
  saveCfg() { try { localStorage.setItem(AI_KEY, JSON.stringify(this.cfg)); } catch (e) {} },
  get provider() { return PROVIDERS[this.cfg.provider] ? this.cfg.provider : "anthropic"; },
  get base() { return (this.provider === "custom" ? (this.cfg.baseUrl || "") : PROVIDERS[this.provider].base).replace(/\/+$/, ""); },
  get configured() { const P = PROVIDERS[this.provider]; return !!(this.cfg.model || this.provider === "anthropic") && (P.needsKey ? !!this.cfg.key : !!this.base); },
  get mode() { if (this.sample) return "claude"; if (!this.framed && this.configured) return "key"; return null; },
  ready() { return !!this.mode; },
  label() { return this.mode === "claude" ? (typeof window !== "undefined" && window.__appdeskServer ? "Application Desk service · " + (window.__appdeskModel || "connected") : "Your Claude account") : this.mode === "key" ? PROVIDERS[this.provider].name + " — " + (this.cfg.model || PROVIDERS.anthropic.models[0]) : "Not connected"; },
  async text(input, o) {
    o = o || {};
    if (this.mode === "claude") {
      const r = await this.sample(input, { signal: o.signal, onText: o.onText, modelTier: o.quick ? "quick" : "default", cache: false });
      return r.text;
    }
    if (this.mode === "key") return this.provider === "anthropic" ? this.api(input, o) : this.openai(input, o);
    throw { code: "no_ai" };
  },
  async json(prompt, o) {
    o = o || {};
    if (this.mode === "claude") return this.sample.json(prompt, { signal: o.signal, modelTier: "default" });
    const txt = await this.text(prompt + "\n\nReply with only the JSON value, no other text.", Object.assign({}, o, { onText: null }));
    return parseLooseJSON(txt);
  },
  async openai(input, o) {
    const messages = typeof input === "string" ? [{ role: "user", content: input }] : input.map(m => ({ role: m.role, content: m.content }));
    const stream = !!o.onText, headers = { "content-type": "application/json" };
    if (this.cfg.key) headers.authorization = "Bearer " + this.cfg.key;
    let res;
    try { res = await fetch(this.base + "/chat/completions", { method: "POST", signal: o.signal, headers, body: JSON.stringify({ model: this.cfg.model, messages, stream }) }); }
    catch (e) { throw { code: e && e.name === "AbortError" ? "cancelled" : "network" }; }
    if (!res.ok) {
      let msg = ""; try { const d = await res.json(); msg = (d.error && (d.error.message || d.error)) || ""; if (Array.isArray(d) && d[0] && d[0].error) msg = d[0].error.message; } catch (e) {}
      throw { code: res.status === 401 || res.status === 403 ? "bad_key" : res.status === 429 ? "rate_limited" : res.status === 404 ? "bad_model" : "api_error", message: String(msg) };
    }
    if (!stream) { const d = await res.json(); return (d.choices && d.choices[0] && d.choices[0].message && d.choices[0].message.content) || ""; }
    const reader = res.body.getReader(), dec = new TextDecoder();
    let buf = "", text = "";
    try {
      for (;;) {
        const { value, done } = await reader.read(); if (done) break;
        buf += dec.decode(value, { stream: true });
        let i;
        while ((i = buf.indexOf("\n")) >= 0) {
          const line = buf.slice(0, i).trim(); buf = buf.slice(i + 1);
          if (!line.startsWith("data:")) continue;
          const data = line.slice(5).trim(); if (data === "[DONE]") continue;
          let d; try { d = JSON.parse(data); } catch (e) { continue; }
          const delta = d.choices && d.choices[0] && d.choices[0].delta && d.choices[0].delta.content;
          if (delta) { text += delta; o.onText({ text, delta }); }
        }
      }
    } catch (e) { if (e && e.name === "AbortError") throw { code: "cancelled", text }; throw e; }
    return text;
  },
  async api(input, o) {
    const messages = typeof input === "string" ? [{ role: "user", content: input }] : input.map(m => ({ role: m.role, content: m.content }));
    const stream = !!o.onText;
    let res;
    try {
      res = await fetch("https://api.anthropic.com/v1/messages", {
        method: "POST", signal: o.signal,
        headers: { "content-type": "application/json", "x-api-key": this.cfg.key, "anthropic-version": "2023-06-01", "anthropic-dangerous-direct-browser-access": "true" },
        body: JSON.stringify({ model: this.cfg.model || PROVIDERS.anthropic.models[0], max_tokens: 8000, messages, stream })
      });
    } catch (e) { throw { code: e && e.name === "AbortError" ? "cancelled" : "network" }; }
    if (!res.ok) {
      let msg = ""; try { msg = (await res.json()).error.message; } catch (e) {}
      throw { code: res.status === 401 ? "bad_key" : res.status === 429 ? "rate_limited" : res.status === 404 ? "bad_model" : "api_error", message: msg };
    }
    if (!stream) { const d = await res.json(); return (d.content || []).filter(c => c.type === "text").map(c => c.text).join(""); }
    const reader = res.body.getReader(), dec = new TextDecoder();
    let buf = "", text = "";
    try {
      for (;;) {
        const { value, done } = await reader.read(); if (done) break;
        buf += dec.decode(value, { stream: true });
        let i;
        while ((i = buf.indexOf("\n\n")) >= 0) {
          const ev = buf.slice(0, i); buf = buf.slice(i + 2);
          const line = ev.split("\n").find(l => l.startsWith("data:")); if (!line) continue;
          let d; try { d = JSON.parse(line.slice(5)); } catch (e) { continue; }
          if (d.type === "content_block_delta" && d.delta && d.delta.type === "text_delta") { text += d.delta.text; o.onText({ text, delta: d.delta.text }); }
          if (d.type === "error") throw { code: "api_error", message: d.error && d.error.message, text };
        }
      }
    } catch (e) { if (e && e.name === "AbortError") throw { code: "cancelled", text }; throw e; }
    return text;
  }
};
