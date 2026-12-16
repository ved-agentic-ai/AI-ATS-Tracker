#!/usr/bin/env node
// Re-records tests/unit/golden/prompts.v1.json from the current prompt templates.
// Run only after an intentional prompt change (and bump that template's version).
import { writeFileSync } from "node:fs";
import { capturePrompts } from "../tests/unit/prompt-harness.mjs";
const out = await capturePrompts();
writeFileSync(new URL("../tests/unit/golden/prompts.v1.json", import.meta.url), JSON.stringify(out, null, 1) + "\n");
console.log("golden prompts updated:", Object.keys(out).length);
