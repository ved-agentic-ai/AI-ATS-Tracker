// Prompt registry, output contracts and truth check (src/ai/prompt-registry.js).
import { test } from "node:test";
import assert from "node:assert/strict";
import { load, clone } from "./load.mjs";
import { loadSchemas } from "../../scripts/build.mjs";

const files = ["generated:prompts", "generated:schemas", "src/ai/prompt-registry.js", "src/export/exporters.js"];
const DESK = { cvToText: cv => [cv.summary].concat((cv.experience || []).flatMap(e => e.bullets || [])).join("\n") };
const m = load(files, ["renderTemplate", "renderPrompt", "promptRef", "validateSchema", "truthCheck", "AIService", "AI_TRACE", "OUTPUT_SCHEMAS"], { DESK, AI: {
  json: async p => (p.includes("FAIL") ? Promise.reject({ code: "invalid_json" }) : { summary: 1 }),
  text: async () => "ok" } });

test("templates fill values and show blocks only when set", () => {
  const t = "A {{x}}.{{#extra}} Extra: {{extra}}.{{/extra}} End";
  assert.equal(m.renderTemplate(t, { x: 1, extra: "" }), "A 1. End");
  assert.equal(m.renderTemplate(t, { x: 1, extra: "yes" }), "A 1. Extra: yes. End");
});

test("a missing value is an error, not a silent gap", () => {
  assert.throws(() => m.renderTemplate("{{nope}}", {}), /Prompt variable missing: nope/);
  assert.throws(() => m.renderPrompt("no.such.prompt", {}), /Unknown prompt/);
});

test("values are inserted literally ($ and {{ }} in user text stay as typed)", () => {
  assert.equal(m.renderTemplate("[{{v}}]", { v: "$& {{x}}" }), "[$& {{x}}]");
});

test("prompt references carry the version", () => {
  assert.match(m.promptRef("cv.tailor"), /^cv\.tailor@\d+$/);
});

test("output contracts catch wrong types, enums and missing fields", () => {
  const fit = m.OUTPUT_SCHEMAS["fit-assess"];
  const good = { requirements: [{ requirement: "Java", type: "must", status: "met" }], verdict: "good", score: 80, summary: "", fits: [], gaps: [] };
  assert.equal(m.validateSchema(fit, good).length, 0);
  const bad = { requirements: [{ requirement: "Java", type: "maybe", status: "met" }], verdict: "great", score: 140, fits: [] };
  const errs = clone(m.validateSchema(fit, bad)).join("\n");
  for (const s of ["type: not one of", "verdict: not one of", "score: above", "summary: missing", "gaps: missing"]) assert.ok(errs.includes(s), s);
});

test("every AI schema is valid JSON with an $id", () => {
  for (const [id, s] of Object.entries(loadSchemas())) assert.equal(s.$id, id);
});

test("AIService records prompt id, version and contract issues", async () => {
  await m.AIService.json("cv.tailor", "prompt text");
  const last = m.AI_TRACE[m.AI_TRACE.length - 1];
  assert.equal(last.id, "cv.tailor");
  assert.equal(last.ok, true);
  assert.ok(last.issues.some(i => i.includes("summary")), "summary must be a string");
  await assert.rejects(m.AIService.json("cv.tailor", "FAIL"));
  assert.equal(m.AI_TRACE[m.AI_TRACE.length - 1].ok, false);
});

test("truth check flags bold terms and numbers the evidence doesn't contain", () => {
  const master = { summary: "Java and **Kafka**, **40%** faster.", experience: [] };
  const tailored = { summary: "Java and **Kafka**, **40%** faster.", experience: [{ bullets: ["**Kubernetes:** cut costs by **25%**"] }], projects: [] };
  const flags = clone(m.truthCheck(tailored, master, "Notes: Kubernetes on OpenShift"));
  assert.ok(flags.includes("25%"));
  assert.ok(!flags.includes("Kafka") && !flags.includes("Kubernetes") && !flags.includes("40%"));
});
