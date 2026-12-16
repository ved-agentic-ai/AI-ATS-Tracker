// Prompt contracts (specs/AI_CONTRACTS.md): every prompt the app sends is rendered from
// prompts/*.md and matches its golden snapshot. A prompt edit must bump the template's
// version and refresh the snapshot on purpose:  npm run golden:prompts
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { capturePrompts } from "./prompt-harness.mjs";
import { loadPrompts, loadSchemas } from "../../scripts/build.mjs";

const golden = JSON.parse(readFileSync(new URL("./golden/prompts.v1.json", import.meta.url), "utf8"));
const actual = await capturePrompts();

for (const id of Object.keys(golden)) {
  test(`prompt "${id}" matches its golden snapshot`, () => {
    assert.equal(actual[id], golden[id]);
  });
}

test("every template has id, version and a known output schema", () => {
  const P = loadPrompts(), S = loadSchemas();
  for (const p of Object.values(P)) {
    assert.ok(Number.isInteger(p.version) && p.version > 0, p.id);
    assert.ok(["json", "text"].includes(p.output), p.id);
    if (p.output === "json") assert.ok(S[p.schema], `${p.id} needs a schema`);
  }
});

test("truth rules are part of every generation prompt", () => {
  const truth = loadPrompts()["rules.truth"].body;
  for (const id of ["cv.tailor", "letter.write", "fit.assess", "reply.draft", "fit.gap-answer", "improve.suggest.cv", "chat.application"])
    assert.ok(actual[id].includes(truth), id);
});

test("unconfirmed project facts never reach a prompt", () => {
  for (const [id, p] of Object.entries(actual)) assert.ok(!p.includes("start month"), id);
});
