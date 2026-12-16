// F-LANG-01: detect non-English postings so they get translated.
import { test } from "node:test";
import assert from "node:assert/strict";
import { load } from "./load.mjs";

const { looksEnglish, postingForATS } = load(["generated:prompts", "src/features/language.js"], ["looksEnglish", "postingForATS"]);

test("English vs Swedish detection", () => {
  assert.equal(looksEnglish("We are looking for a Senior Java Developer to join our team and work with the cloud."), true);
  assert.equal(looksEnglish("Vi söker en Senior Javautvecklare till vårt team i Stockholm. Du kommer att arbeta med Java."), false);
});

test("ATS scoring uses the English translation for foreign postings", () => {
  assert.equal(postingForATS({ description: "sv", postingEn: "en", postLang: "Swedish" }), "en");
  assert.equal(postingForATS({ description: "en", postingEn: "", postLang: "English" }), "en");
});
