#!/usr/bin/env node
// Evaluation runner (specs/AI_CONTRACTS.md §5).
//
//   node evals/run.mjs            offline metrics, no network, used as a CI gate
//   node evals/run.mjs --live     also calls a real model with the app's own prompts
//                                 (ANTHROPIC_API_KEY, or OPENAI_API_KEY [+ OPENAI_BASE_URL], optional EVAL_MODEL)
//
// Results are printed and written to evals/results/<timestamp>.json so prompt
// versions can be compared over time.
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import vm from "node:vm";
import { readSource, loadPrompts } from "../scripts/build.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const live = process.argv.includes("--live");
const CASES = JSON.parse(readFileSync(join(root, "evals/cases.json"), "utf8"));
const CAND = JSON.parse(readFileSync(join(root, "evals/candidate.json"), "utf8"));
const PF = JSON.parse(readFileSync(join(root, "tests/e2e/fixtures/portfolio.json"), "utf8"));

// Offline gates: the run fails below these.
const GATES = { keywordRecallEnglish: 0.95, softRecall: 0.9, languageAccuracy: 1.0, retrievalRecallAt3: 1.0, atsRanking: 1.0, maxPromptChars: 40000 };

const FILES = ["generated:prompts", "generated:schemas", "src/ai/prompt-registry.js", "src/ai/providers.js", "src/ai/json-parse.js",
  "src/ai/rag.js", "src/export/blocks.js", "src/export/exporters.js", "src/domain/cv-model.js", "src/ai/errors.js", "src/ai/prompts.js",
  "src/domain/merge.js", "src/ai/knowledge-base.js", "src/features/fit.js", "src/features/scores.js", "src/features/language.js"];

function makeApp() {
  const ctx = vm.createContext({ console, fetch, AbortController, TextDecoder, setTimeout, clearTimeout,
    toast: () => {}, renderView: () => {}, saveJob: () => {}, h: () => ({}), append: () => {}, $: () => null,
    clone: o => JSON.parse(JSON.stringify(o == null ? null : o)), uid: () => "u" });
  vm.runInContext(readSource("src/domain/ats-engine.js") + "\n" + readSource("src/export/desk-pdf.js"), ctx);
  vm.runInContext(FILES.map(readSource).join("\n") + `
    ;globalThis.__app = { AI, AIService, AI_TRACE, analyzeATS, extractJobKeywords, looksEnglish, retrieve, projectChunks,
      cvPrompt, letterPrompt, fitPrompt, mergeCV, letterFrom, normFit, normCV, truthCheck, validateSchema, OUTPUT_SCHEMAS, DESK };`, ctx);
  ctx.S = { master: { cv: CAND.cv, letterFacts: CAND.letterFacts, styleLetter: CAND.styleLetter },
    projects: PF.projects.map(p => ({ id: "pf-" + p.id, title: p.title, use: true, data: p })), jobs: [], ui: {} };
  vm.runInContext("S = globalThis.S", ctx);
  return ctx.__app;
}

const pct = x => (x * 100).toFixed(0) + "%";
const app = makeApp();
const report = { at: new Date().toISOString(), prompts: Object.fromEntries(Object.values(loadPrompts()).map(p => [p.id, p.version])), offline: {}, live: null };

// ---------- offline ----------
let kwHit = 0, kwAll = 0, enHit = 0, enAll = 0, softHit = 0, softAll = 0, langOk = 0, rank = 0, maxChars = 0;
const perCase = [];
const weakCv = "Graphic designer. Photoshop, Illustrator and InDesign. Branding for retail clients.";
for (const c of CASES.cases) {
  const kw = app.extractJobKeywords(c.posting);
  const found = new Set(kw.hardSkills.map(s => s.toLowerCase()));
  const missed = c.expect.hard.filter(s => !found.has(s.toLowerCase()));
  kwHit += c.expect.hard.length - missed.length; kwAll += c.expect.hard.length;
  if (c.lang === "English") { enHit += c.expect.hard.length - missed.length; enAll += c.expect.hard.length; }
  const softFound = new Set(kw.softSkills.map(s => s.toLowerCase()));
  softHit += c.expect.soft.filter(s => softFound.has(s.toLowerCase())).length; softAll += c.expect.soft.length;
  const english = app.looksEnglish(c.posting);
  if (english === (c.lang === "English")) langOk++;
  const strong = app.analyzeATS(app.DESK.cvToText(CAND.cv), c.posting).overallScore;
  const weak = app.analyzeATS(weakCv, c.posting).overallScore;
  if (strong > weak) rank++;
  const chars = app.cvPrompt({ cv: CAND.cv, letterFacts: CAND.letterFacts }, c.posting, "").length;
  maxChars = Math.max(maxChars, chars);
  perCase.push({ id: c.id, missedKeywords: missed, detectedEnglish: english, atsStrong: strong, atsWeak: weak, cvPromptChars: chars });
}
const chunks = PF.projects.map(p => ({ id: "pf-" + p.id, title: p.title, data: p })).flatMap(app.projectChunks);
const retr = CASES.retrieval.map(r => ({ q: r.q, ok: app.retrieve(r.q, chunks, 3).some(c => c.ref === r.expect) }));
const o = report.offline = {
  keywordRecallEnglish: enHit / enAll, keywordRecallRaw: kwHit / kwAll, softRecall: softAll ? softHit / softAll : 1, languageAccuracy: langOk / CASES.cases.length,
  retrievalRecallAt3: retr.filter(r => r.ok).length / retr.length, atsRanking: rank / CASES.cases.length, maxPromptChars: maxChars, cases: perCase, retrieval: retr,
};
console.log("Offline evaluation");
console.log(`  keyword recall, English      ${pct(o.keywordRecallEnglish)}   soft skills ${pct(o.softRecall)}`);
console.log(`  keyword recall, raw non-EN   ${pct((kwHit - enHit) / (kwAll - enAll))}  (info: the app scores translated postings; inflected words are missed)`);
console.log(`  language detection           ${pct(o.languageAccuracy)}`);
console.log(`  retrieval recall@3           ${pct(o.retrievalRecallAt3)}`);
console.log(`  ATS ranks matching CV higher ${pct(o.atsRanking)}`);
console.log(`  largest cv.tailor prompt     ${o.maxPromptChars} chars`);
perCase.filter(c => c.missedKeywords.length).forEach(c => console.log(`    ${c.id}: missed ${c.missedKeywords.join(", ")}`));
const failed = Object.entries(GATES).filter(([k, v]) => (k === "maxPromptChars" ? o[k] > v : o[k] < v));

// ---------- live ----------
if (live) {
  const key = process.env.ANTHROPIC_API_KEY || process.env.OPENAI_API_KEY;
  if (!key) { console.error("\n--live needs ANTHROPIC_API_KEY or OPENAI_API_KEY"); process.exit(2); }
  app.AI.framed = false; app.AI.sample = null;
  app.AI.cfg = process.env.ANTHROPIC_API_KEY
    ? { provider: "anthropic", key, model: process.env.EVAL_MODEL || "claude-sonnet-5-5" }
    : { provider: process.env.OPENAI_BASE_URL ? "custom" : "openai", key, baseUrl: process.env.OPENAI_BASE_URL || "", model: process.env.EVAL_MODEL || "gpt-4o-mini" };
  const master = { cv: CAND.cv, letterFacts: CAND.letterFacts, styleLetter: CAND.styleLetter };
  const kb = chunks.map(c => c.text).join("\n");
  const rows = [];
  console.log(`\nLive evaluation (${app.AI.label()})`);
  for (const c of CASES.cases) {
    const row = { id: c.id };
    try {
      const t0 = Date.now();
      const [rc, rl, rf] = await Promise.all([
        app.AIService.json("cv.tailor", app.cvPrompt(master, c.posting, ""), {}),
        app.AIService.json("letter.write", app.letterPrompt(master, c.posting, ""), {}),
        app.AIService.json("fit.assess", app.fitPrompt(CAND.cv, c.posting), {}),
      ]);
      row.seconds = (Date.now() - t0) / 1000;
      row.schemaIssues = {
        cv: app.validateSchema(app.OUTPUT_SCHEMAS["cv-tailor"], rc).length,
        letter: app.validateSchema(app.OUTPUT_SCHEMAS["letter-write"], rl).length,
        fit: app.validateSchema(app.OUTPUT_SCHEMAS["fit-assess"], rf).length,
      };
      const tailored = app.mergeCV(CAND.cv, rc);
      row.atsBefore = app.analyzeATS(app.DESK.cvToText(CAND.cv), c.posting).overallScore;
      row.atsAfter = app.analyzeATS(app.DESK.cvToText(tailored), c.posting).overallScore;
      row.truthFlags = app.truthCheck(tailored, CAND.cv, kb);
      const fit = app.normFit(rf);
      row.fitVerdict = fit.verdict; row.fitExpected = c.expect.fit; row.fitOk = c.expect.fit.includes(fit.verdict);
      row.letterWords = app.letterFrom(rl).paragraphs.join(" ").split(/\s+/).length;
    } catch (e) { row.error = (e && (e.code || e.message)) || String(e); }
    rows.push(row);
    console.log(`  ${c.id.padEnd(14)} ${row.error ? "ERROR " + row.error : `ATS ${row.atsBefore}→${row.atsAfter}  fit ${row.fitVerdict}${row.fitOk ? "" : " (expected " + row.fitExpected.join("/") + ")"}  truth flags ${row.truthFlags.length}  schema issues ${Object.values(row.schemaIssues).reduce((a, b) => a + b, 0)}  ${row.seconds.toFixed(1)} s`}`);
  }
  const okRows = rows.filter(r => !r.error);
  report.live = {
    model: app.AI.label(), cases: rows,
    summary: {
      errors: rows.length - okRows.length,
      schemaValidRate: okRows.filter(r => Object.values(r.schemaIssues).every(n => n === 0)).length / (okRows.length || 1),
      meanAtsLift: okRows.reduce((a, r) => a + (r.atsAfter - r.atsBefore), 0) / (okRows.length || 1),
      truthFlagsPerCase: okRows.reduce((a, r) => a + r.truthFlags.length, 0) / (okRows.length || 1),
      fitAccuracy: okRows.filter(r => r.fitOk).length / (okRows.length || 1),
      meanSeconds: okRows.reduce((a, r) => a + r.seconds, 0) / (okRows.length || 1),
    },
  };
  const s = report.live.summary;
  console.log(`  schema-valid ${pct(s.schemaValidRate)}  mean ATS lift ${s.meanAtsLift.toFixed(1)}  truth flags/case ${s.truthFlagsPerCase.toFixed(1)}  fit accuracy ${pct(s.fitAccuracy)}  ${s.meanSeconds.toFixed(1)} s/case`);
}

mkdirSync(join(root, "evals/results"), { recursive: true });
const out = join(root, "evals/results", report.at.replace(/[:.]/g, "-") + (live ? "-live" : "") + ".json");
if (live || process.argv.includes("--save")) { writeFileSync(out, JSON.stringify(report, null, 2) + "\n"); console.log("\nSaved " + out); }
if (failed.length) { console.error("\nGate failed: " + failed.map(([k, v]) => `${k} ${o[k]} (gate ${v})`).join(", ")); process.exit(1); }
console.log("\nAll offline gates passed.");
