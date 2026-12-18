#!/usr/bin/env node
// Records golden outputs from the browser app's JavaScript (the reference implementation) so the Java port can
// prove it behaves identically: ATS scores, CV text, chunking and BM25 retrieval.
//   node application-desk-java/scripts/record-parity-golden.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import vm from "node:vm";

const here = dirname(fileURLToPath(import.meta.url));
const web = join(here, "..", "..", "ApplicationDesk");
const out = join(here, "..", "src", "test", "resources", "parity");
const ctx = vm.createContext({ console });
for (const f of ["src/domain/ats-engine.js", "src/export/desk-pdf.js", "src/ai/rag.js", "src/export/blocks.js", "src/export/exporters.js"]) vm.runInContext(readFileSync(join(web, f), "utf8"), ctx, { filename: f });
vm.runInContext(`globalThis.__x = { analyzeATS, extractJobKeywords, cvToText: DESK.cvToText, projectChunks, retrieve, cvBlocks, letterBlocks, blocksToText };`, ctx);
const X = ctx.__x;
const J = o => JSON.parse(JSON.stringify(o));

const cases = JSON.parse(readFileSync(join(web, "evals/cases.json"), "utf8"));
const cand = JSON.parse(readFileSync(join(web, "evals/candidate.json"), "utf8"));
const cvText = X.cvToText(cand.cv);
const docs = { candidate: cvText, weak: "Graphic designer. Photoshop, Illustrator and InDesign. Branding for retail clients.",
  letter: "Re: Application for Lead Java Developer\nDear Hiring Team,\nI build Java and Kafka services on AWS with Spring Boot.\nI mentor developers." };
const ats = [];
for (const c of cases.cases) for (const [doc, text] of Object.entries(docs)) {
  const a = X.analyzeATS(text, c.posting);
  ats.push({ case: c.id, doc, posting: c.posting, text, keywords: J(X.extractJobKeywords(c.posting)),
    result: J({ overallScore: a.overallScore, keywordScore: a.keywordScore, hardSkillsScore: a.hardSkillsScore, softSkillsScore: a.softSkillsScore,
      formatScore: a.formatScore, marketScore: a.swedishMarketScore, hardHit: a.hardHit, hardMiss: a.hardMiss, softHit: a.softHit, softMiss: a.softMiss,
      genHit: a.genHit, genMiss: a.genMiss }) });
}
writeFileSync(join(out, "ats-golden.json"), JSON.stringify({ candidateCvText: cvText, cases: ats }, null, 1) + "\n");

const pf = JSON.parse(readFileSync(join(web, "tests/e2e/fixtures/portfolio.json"), "utf8"));
const notes = pf.projects.map(p => ({ id: "pf-" + p.id, title: p.title, data: p }));
notes.push({ id: "pf-text", title: "Plain notes", data: "First paragraph about Kafka consumers.\n\nSecond paragraph about AWS Lambda and S3.\n\n" + "Long ".repeat(300) });
const chunks = notes.flatMap(X.projectChunks);
const queries = cases.retrieval.map(r => r.q).concat(["Kafka Java SQL Spring", "AWS Lambda", "zebra quantum violin", "mainframe"]);
const retrieval = queries.flatMap(q => [3, 8].map(k => ({ q, k, budget: 1500, refs: J(X.retrieve(q, chunks, k, 1500).map(c => c.title)) })));
writeFileSync(join(out, "rag-golden.json"), JSON.stringify({ notes, chunks: J(chunks), retrieval }, null, 1) + "\n");
console.log("ats cases:", ats.length, "chunks:", chunks.length, "retrieval cases:", retrieval.length);

// Plain-text export of the reference candidate's CV and a letter (export parity).
const letter = { date: "15 January 2026", toLabel: "Hiring Team", toLine: "Acme AB, Stockholm", re: "Re: Application for Lead Java Developer",
  salutation: "Dear Hiring Team,", paragraphs: ["I build **Java** services.", "**Streaming.** Kafka at 35,000 events a day."], closing: "Sincerely," };
writeFileSync(join(out, "export-golden.json"), JSON.stringify({ letter, cvText: X.blocksToText(X.cvBlocks(cand.cv)), letterText: X.blocksToText(X.letterBlocks(cand.cv, letter)) }, null, 1) + "\n");
console.log("export golden written");
