// F-JOB-DOCS: employer documents next to the posting in prompts, and (when marked) in the ATS keyword source.
import { test } from "node:test";
import assert from "node:assert/strict";
import { load } from "./load.mjs";

const { postingWithDocs, atsDocsText, jobDocs } = load(["src/features/employer-docs.js"], ["postingWithDocs", "atsDocsText", "jobDocs"]);

const job = (description, docs) => ({ description, docs });

test("without documents the posting is returned as before (same slice)", () => {
  assert.equal(postingWithDocs(job("Senior Java developer"), 100), "Senior Java developer");
  assert.equal(postingWithDocs(job("x".repeat(500)), 100), "x".repeat(100));
  assert.equal(postingWithDocs({ description: "a", docs: "not a list" }, 10), "a");
});

test("documents follow the posting under a clear heading, with their names", () => {
  const out = postingWithDocs(job("Backend role at Acme.", [{ name: "Role profile.pdf", text: "Must know Kafka." }]), 5000);
  assert.ok(out.startsWith("Backend role at Acme.\n\nEMPLOYER DOCUMENTS"));
  assert.ok(out.includes("not the candidate"));
  assert.ok(out.includes("--- Document: Role profile.pdf ---\nMust know Kafka."));
});

test("the whole text stays within the budget and the posting keeps at least half of it", () => {
  const out = postingWithDocs(job("P".repeat(9000), [{ name: "a.pdf", text: "A".repeat(9000) }, { name: "b.docx", text: "B".repeat(9000) }]), 10000);
  assert.ok(out.length <= 10000, String(out.length));
  assert.ok(out.startsWith("P".repeat(5000)));
  assert.ok(out.includes("A".repeat(1000)) && out.includes("B".repeat(1000)));
});

test("a document identical to the posting is not repeated; empty documents are ignored", () => {
  const out = postingWithDocs(job("Same text", [{ name: "jd.pdf", text: "Same text" }, { name: "empty.pdf", text: "  " }]), 1000);
  assert.equal(out, "Same text");
  assert.equal(jobDocs(job("x", [{ name: "e", text: "" }, null])).length, 0);
});

test("only documents marked for ATS add keywords", () => {
  const j = job("p", [{ name: "jd.pdf", text: "Kubernetes Terraform", ats: true }, { name: "brochure.pdf", text: "Our values", ats: false }]);
  assert.equal(atsDocsText(j), "Kubernetes Terraform");
});

test("a document marked as the posting is not repeated among the reference documents or in the ATS extra text", () => {
  const j = job("Edited job description", [{ name: "jd.pdf", text: "Job description", asPosting: true, ats: true }, { name: "deck.pdf", text: "About us" }]);
  const out = postingWithDocs(j, 5000);
  assert.ok(!out.includes("--- Document: jd.pdf"));
  assert.ok(out.includes("--- Document: deck.pdf"));
  assert.equal(atsDocsText(j), "");
});
