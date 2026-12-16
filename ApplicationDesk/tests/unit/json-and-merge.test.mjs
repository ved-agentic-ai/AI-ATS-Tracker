// AI output handling: tolerant JSON parsing and merging a tailored CV into the master
// without losing or inventing structure (TRUTH rule support).
import { test } from "node:test";
import assert from "node:assert/strict";
import { load, clone } from "./load.mjs";

const { parseLooseJSON } = load(["src/ai/json-parse.js"], ["parseLooseJSON"]);
const { mergeCV, normCV, normLetter } = load(["src/domain/cv-model.js", "src/domain/merge.js"], ["mergeCV", "normCV", "normLetter"], { clone, DESK: {} });

test("parses plain, fenced and wrapped JSON", () => {
  assert.deepEqual(clone(parseLooseJSON('{"a":1}')), { a: 1 });
  assert.deepEqual(clone(parseLooseJSON('Here:\n```json\n{"a":2}\n```')), { a: 2 });
  assert.deepEqual(clone(parseLooseJSON('Sure! {"a":3} hope it helps')), { a: 3 });
});

test("unreadable output raises invalid_json", () => {
  assert.throws(() => parseLooseJSON("not json"), e => e.code === "invalid_json");
});

const master = normCV({ name: "A", title: "Dev", summary: "old",
  experience: [{ role: "Dev", company: "X", bullets: ["a", "b", "c"] }],
  projects: [{ name: "P1", bullets: ["p"] }, { name: "P2", bullets: ["q"] }],
  skills: [{ category: "Programming", items: "Java" }, { category: "Cloud", items: "AWS" }] });

test("merge keeps employers, roles and dates; only rewrites allowed fields", () => {
  const out = mergeCV(master, { summary: "new", experience: [{ i: 0, bullets: ["x", "y"] }], projectOrder: [1, 0], skillsOrder: ["Cloud"] });
  assert.equal(out.summary, "new");
  assert.equal(out.experience[0].company, "X");
  assert.deepEqual(clone(out.experience[0].bullets), ["x", "y"]);
  assert.deepEqual(clone(out.projects.map(p => p.name)), ["P2", "P1"]);
  assert.equal(out.skills[0].category, "Cloud");
});

test("merge ignores out-of-range indexes and junk", () => {
  const out = mergeCV(master, { experience: [{ i: 7, bullets: ["ghost"] }], projectOrder: [9, 0, 0] });
  assert.equal(out.experience.length, 1);
  assert.deepEqual(clone(out.projects.map(p => p.name)), ["P1", "P2"]);
  assert.deepEqual(clone(mergeCV(master, null)), clone(master));
});

test("letters get safe defaults", () => {
  const l = normLetter({ paragraphs: "x" });
  assert.deepEqual(clone(l.paragraphs), []);
  assert.equal(l.closing, "Sincerely,");
});
