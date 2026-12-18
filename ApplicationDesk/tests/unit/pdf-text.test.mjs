// F-EXP-01: text for the standard PDF fonts keeps Latin-1 (Nordic letters), drops other accents and maps letters
// with a stroke, so names never print with "?" (Sławińska → Slawinska).
import { test } from "node:test";
import assert from "node:assert/strict";
import { load } from "./load.mjs";

const { DESK } = load(["src/export/desk-pdf.js"], ["DESK"]);

test("Central European names print without question marks", () => {
  assert.equal(DESK.clean("Sławińska"), "Slawinska");
  assert.equal(DESK.clean("Łódź Gdańsk"), "Lódz Gdansk");
  assert.equal(DESK.clean("Đorđe Dvořák"), "Dorde Dvorák");
  assert.equal(DESK.clean("Åsa Østergård"), "Åsa Østergård");
});
