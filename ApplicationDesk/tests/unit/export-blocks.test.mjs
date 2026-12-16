// F-EXP-03: CV and letter become format-neutral blocks; plain text keeps every section.
import { test } from "node:test";
import assert from "node:assert/strict";
import { load } from "./load.mjs";

const { cvBlocks, letterBlocks, blocksToText } = load(["src/export/blocks.js", "src/export/exporters.js"], ["cvBlocks", "letterBlocks", "blocksToText"]);
const cv = { name: "Alex Example", title: "Backend Developer", contacts: [{ label: "Email", value: "alex@example.com" }],
  summary: "Java and **Kafka**.", experience: [{ role: "Dev", company: "X", dates: "2020 – now", bullets: ["**Lead:** did things"] }],
  projects: [], skills: [{ category: "Cloud", items: "AWS" }], certifications: [], education: [], languages: [] };

test("CV text contains name, sections and bullets without markdown", () => {
  const t = blocksToText(cvBlocks(cv)).toLowerCase();
  for (const s of ["alex example", "summary", "work experience", "lead: did things", "aws"]) assert.ok(t.includes(s), s);
  assert.ok(!t.includes("**"));
});

test("letter blocks keep the paragraphs in order", () => {
  const L = { date: "1 January 2026", toLabel: "Hiring Team", toLine: "Acme", re: "Re: Application", salutation: "Dear Team,", paragraphs: ["One.", "Two."], closing: "Sincerely," };
  const t = blocksToText(letterBlocks(cv, L));
  assert.ok(t.indexOf("One.") < t.indexOf("Two."));
  assert.ok(t.includes("Dear Team,") && t.includes("Sincerely,"));
});
