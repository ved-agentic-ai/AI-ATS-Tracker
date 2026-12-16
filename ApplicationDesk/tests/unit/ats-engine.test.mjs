// F-ATS-01: keyword-based ATS scoring of a CV against a posting.
import { test } from "node:test";
import assert from "node:assert/strict";
import { load } from "./load.mjs";

const { analyzeATS, extractJobKeywords } = load(["src/domain/ats-engine.js"], ["analyzeATS", "extractJobKeywords"]);
const JD = "Senior Java Developer. Must have Java, Spring Boot, Kafka, AWS and SQL. Kubernetes is a plus. Strong communication.";
const strong = "Senior Java Developer with Java, Spring Boot, Kafka, AWS, SQL and Kubernetes. Communication and mentoring.";
const weak = "Graphic designer with Photoshop and Illustrator.";

test("scores are bounded 0..100", () => {
  for (const cv of [strong, weak, ""]) {
    const a = analyzeATS(cv, JD);
    if (!a) continue;
    assert.ok(a.overallScore >= 0 && a.overallScore <= 100, `score ${a.overallScore}`);
  }
});

test("a matching CV scores higher than an unrelated one", () => {
  assert.ok(analyzeATS(strong, JD).overallScore > analyzeATS(weak, JD).overallScore);
});

test("keywords found in the posting include its hard skills", () => {
  const kw = JSON.stringify(extractJobKeywords(JD)).toLowerCase();
  for (const k of ["java", "kafka", "aws", "sql"]) assert.ok(kw.includes(k), k);
});

test("scoring is deterministic", () => {
  assert.deepEqual(analyzeATS(strong, JD), analyzeATS(strong, JD));
});
