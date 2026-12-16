// Loads browser-style source files (shared top-level scope, no import/export) into an
// isolated vm context and returns the requested top-level names. This lets the pure
// layers (domain, ai/rag, export blocks) be unit-tested without a browser.
import { readFileSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import vm from "node:vm";

const root = join(dirname(fileURLToPath(import.meta.url)), "..", "..");

export function load(files, names, globals = {}) {
  const code = files.map(f => readFileSync(join(root, f), "utf8")).join("\n");
  const ctx = vm.createContext({ console, ...globals });
  const grab = `\n;globalThis.__out = {${names.map(n => `${n}: typeof ${n} === "undefined" ? undefined : ${n}`).join(",")}};`;
  vm.runInContext(code + grab, ctx, { filename: files.join("+") });
  return ctx.__out;
}
export const clone = o => JSON.parse(JSON.stringify(o == null ? null : o));
