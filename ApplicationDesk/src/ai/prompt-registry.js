// ---------- prompt registry: versioned templates from prompts/*.md (see specs/AI_CONTRACTS.md) ----------
// PROMPTS is generated at build time from prompts/*.md: { id: { version, output, schema, body } }.
// Templates use {{name}} for values and {{#name}}...{{/name}} for blocks shown only when name is truthy.
function renderTemplate(body, vars) {
  return body
    .replace(/\{\{#(\w+)\}\}([\s\S]*?)\{\{\/\1\}\}/g, (_, k, inner) => (vars[k] ? inner : ""))
    .replace(/\{\{(\w+)\}\}/g, (_, k) => {
      if (!(k in vars)) throw new Error("Prompt variable missing: " + k);
      return String(vars[k]);
    });
}
function renderPrompt(id, vars) {
  const p = PROMPTS[id];
  if (!p) throw new Error("Unknown prompt: " + id);
  return renderTemplate(p.body, vars || {});
}
const promptRef = id => id + "@" + (PROMPTS[id] ? PROMPTS[id].version : "?");

// ---------- AI output contracts: JSON Schema subset, checked on every JSON answer ----------
// OUTPUT_SCHEMAS is generated at build time from specs/schemas/ai/*.schema.json.
function validateSchema(schema, v, path, errs) {
  path = path || "$"; errs = errs || [];
  if (!schema) return errs;
  const t = Array.isArray(v) ? "array" : v === null ? "null" : typeof v;
  const types = [].concat(schema.type || []);
  if (types.length && !types.some(x => x === t || (x === "integer" && t === "number" && Number.isInteger(v)))) { errs.push(path + ": expected " + types.join("|") + ", got " + t); return errs; }
  if (schema.enum && !schema.enum.includes(v)) errs.push(path + ": not one of " + schema.enum.join(", "));
  if (t === "number" && schema.minimum != null && v < schema.minimum) errs.push(path + ": below " + schema.minimum);
  if (t === "number" && schema.maximum != null && v > schema.maximum) errs.push(path + ": above " + schema.maximum);
  if (t === "object") {
    (schema.required || []).forEach(k => { if (!(k in v)) errs.push(path + "." + k + ": missing"); });
    Object.entries(schema.properties || {}).forEach(([k, s]) => { if (k in v) validateSchema(s, v[k], path + "." + k, errs); });
  }
  if (t === "array" && schema.items) v.slice(0, 50).forEach((x, i) => validateSchema(schema.items, x, path + "[" + i + "]", errs));
  return errs;
}

// ---------- AIService: one entry point for every model call (facade over AI) ----------
// Adds the prompt id and version, timing, output-contract checks and a local trace to
// AI.json / AI.text. Validation reports problems in the trace; the normalisers that
// follow each call (mergeCV, normFit, letterFrom, ...) still decide what is usable.
const AI_TRACE = [];
function traceAI(entry) {
  AI_TRACE.push(entry);
  if (AI_TRACE.length > 50) AI_TRACE.shift();
}
const AIService = {
  async json(id, prompt, opts) {
    const t0 = Date.now(), p = PROMPTS[id] || {};
    if (typeof window !== "undefined") window.__appdeskPromptId = id; // read synchronously by the service bridge, so the service can trace id@version
    try {
      const out = await AI.json(prompt, opts);
      const errs = p.schema ? validateSchema(OUTPUT_SCHEMAS[p.schema], out) : [];
      traceAI({ id, version: p.version, at: t0, ms: Date.now() - t0, chars: prompt.length, ok: true, issues: errs.slice(0, 8) });
      return out;
    } catch (e) {
      traceAI({ id, version: p.version, at: t0, ms: Date.now() - t0, chars: prompt.length, ok: false, error: (e && e.code) || "error", reason: (e && (e.reason || e.message)) || "" });
      throw e;
    }
  },
  async text(id, input, opts) {
    const t0 = Date.now(), p = PROMPTS[id] || {}, chars = typeof input === "string" ? input.length : JSON.stringify(input).length;
    if (typeof window !== "undefined") window.__appdeskPromptId = id;
    try {
      const out = await AI.text(input, opts);
      traceAI({ id, version: p.version, at: t0, ms: Date.now() - t0, chars, ok: true, issues: [] });
      return out;
    } catch (e) {
      traceAI({ id, version: p.version, at: t0, ms: Date.now() - t0, chars, ok: false, error: (e && e.code) || "error", reason: (e && (e.reason || e.message)) || "" });
      throw e;
    }
  }
};

// ---------- truth check: facts in a tailored document that the evidence does not contain ----------
// Flags bold terms and numbers in the tailored CV that appear neither in the master CV
// nor in the candidate's project notes. A hint for review, not a verdict.
function truthCheck(cv, masterCv, kbText) {
  const norm = s => String(s || "").toLowerCase().replace(/\s+/g, " ");
  const evidence = norm(DESK.cvToText(masterCv) + "\n" + (kbText || ""));
  const doc = [cv.summary || ""].concat((cv.experience || []).flatMap(e => e.bullets || []), (cv.projects || []).flatMap(p => p.bullets || [])).join("\n");
  const found = new Set();
  (doc.match(/\*\*([^*]{2,60})\*\*/g) || []).map(s => s.slice(2, -2).replace(/[:.]$/, "").trim()).forEach(t => { if (t && !evidence.includes(norm(t))) found.add(t); });
  (stripMd(doc).match(/\b\d[\d,.]*\s?(%|percent|x)?/g) || []).map(s => s.trim()).filter(n => /\d/.test(n) && n.length > 1).forEach(n => { if (!evidence.includes(norm(n))) found.add(n); });
  return [...found].slice(0, 12);
}
