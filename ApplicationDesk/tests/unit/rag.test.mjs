// F-GEN-02 / F-CHAT-02: BM25 retrieval over project notes and past applications.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { load } from "./load.mjs";

const { projectChunks, jobChunks, retrieve, fmtChunks } = load(["src/ai/rag.js", "src/features/employer-docs.js"], ["projectChunks", "jobChunks", "retrieve", "fmtChunks"]);
const pf = JSON.parse(readFileSync(new URL("../e2e/fixtures/portfolio.json", import.meta.url)));
const projects = pf.projects.map(p => ({ id: "pf-" + p.id, title: p.title, data: p }));
const chunks = projects.flatMap(projectChunks);

test("project JSON is chunked by section and never includes toConfirm notes", () => {
  assert.ok(chunks.length > 4);
  assert.ok(chunks.every(c => c.src === "project" && c.text.trim()));
  assert.ok(!chunks.some(c => c.text.includes("Exact start month")));
});

test("the most relevant project ranks first", () => {
  const top = retrieve("mainframe time budget thread pool", chunks, 3);
  assert.equal(top[0].ref, "pf-screening-gateway-api");
});

test("respects k and the character budget", () => {
  assert.ok(retrieve("Kafka Java", chunks, 2).length <= 2);
  const small = retrieve("Kafka Java SQL Spring", chunks, 20, 300);
  assert.ok(small.length >= 1);
});

test("no overlap returns nothing", () => {
  assert.equal(retrieve("zebra quantum violin", chunks, 5).length, 0);
});

test("application history becomes searchable chunks, including recruiter replies", () => {
  const job = { id: "job-1", company: "Acme", role: "Engineer", createdAt: 0, description: "Java role",
    replies: [{ from: "them", at: 0, text: "Are you open to relocation to Trondheim?" }] };
  const cs = jobChunks(job);
  const hit = retrieve("relocation Trondheim", cs, 1);
  assert.equal(hit.length, 1);
  assert.match(hit[0].title, /their message/);
  assert.match(fmtChunks(hit), /^\[1\] /);
});
