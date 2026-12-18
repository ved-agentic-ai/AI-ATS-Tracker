#!/usr/bin/env node
// Builds the single-file app (index.html) from src/ using build.manifest.json.
// No dependencies: the output must run as one self-contained HTML file, both as a
// Claude artifact and on any static host (Vercel, Netlify, GitHub Pages, a USB stick).
//
//   node scripts/build.mjs            -> writes index.html
//   node scripts/build.mjs --check    -> fails if index.html is out of date (used in CI)
//   node scripts/build.mjs --out x.html
import { readFileSync, writeFileSync, existsSync, readdirSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { createHash } from "node:crypto";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const read = p => readFileSync(join(root, p), "utf8").replace(/\r\n/g, "\n");

// prompts/*.md -> const PROMPTS = { id: { version, output, schema, body } }
export function parsePrompt(text, file) {
  text = text.replace(/\r\n/g, "\n"); // Windows checkouts: same prompts as Linux
  const m = text.match(/^---\n([\s\S]*?)\n---\n([\s\S]*)$/);
  if (!m) throw new Error(`${file}: missing front matter`);
  const meta = Object.fromEntries(m[1].split("\n").map(l => { const i = l.indexOf(":"); return [l.slice(0, i).trim(), l.slice(i + 1).trim()]; }));
  if (!meta.id || !meta.version) throw new Error(`${file}: id and version are required`);
  return { id: meta.id, version: Number(meta.version), output: meta.output || "text", schema: meta.schema || null, body: m[2].replace(/\n$/, "") };
}
export function loadPrompts() {
  const dir = join(root, "prompts"), out = {};
  for (const f of readdirSync(dir).filter(f => f.endsWith(".md")).sort()) {
    const p = parsePrompt(readFileSync(join(dir, f), "utf8"), f);
    if (out[p.id]) throw new Error(`duplicate prompt id ${p.id}`);
    out[p.id] = p;
  }
  return out;
}
export function loadSchemas() {
  const dir = join(root, "specs/schemas/ai"), out = {};
  for (const f of readdirSync(dir).filter(f => f.endsWith(".schema.json")).sort()) {
    const s = JSON.parse(readFileSync(join(dir, f), "utf8"));
    out[s.$id] = s;
  }
  return out;
}
const GENERATED = {
  "generated:prompts": () => {
    const P = loadPrompts(), S = loadSchemas();
    for (const p of Object.values(P)) if (p.schema && !S[p.schema]) throw new Error(`prompt ${p.id}: unknown schema ${p.schema}`);
    const slim = Object.fromEntries(Object.entries(P).map(([k, v]) => [k, { version: v.version, output: v.output, schema: v.schema, body: v.body }]));
    return "// generated from prompts/*.md by scripts/build.mjs: do not edit here\nconst PROMPTS = Object.freeze(" + JSON.stringify(slim) + ");\n";
  },
  "generated:schemas": () => "// generated from specs/schemas/ai/*.schema.json by scripts/build.mjs: do not edit here\nconst OUTPUT_SCHEMAS = Object.freeze(" + JSON.stringify(loadSchemas()) + ");\n",
};
export const readSource = f => (GENERATED[f] ? GENERATED[f]() : read(f));

export function build() {
  const m = JSON.parse(read("build.manifest.json"));
  let html = read(m.documentStart);
  html += '<style data-app="1">' + m.styles.map(read).join("") + "</style>";
  html += read(m.documentEnd);
  html += m.bundles.map(b => '<script data-app="1">\n' + b.files.map(readSource).join("") + "</script>").join("\n");
  html += read(m.bodyEnd);
  return { html, manifest: m };
}

if (import.meta.url === `file://${process.argv[1]}` || process.argv[1]?.endsWith("build.mjs")) {
  const args = process.argv.slice(2);
  const { html, manifest } = build();
  const outIdx = args.indexOf("--out");
  const out = outIdx >= 0 ? resolve(args[outIdx + 1]) : join(root, manifest.output);
  const sha = createHash("sha256").update(html).digest("hex").slice(0, 12);
  if (args.includes("--check")) {
    const current = existsSync(out) ? readFileSync(out, "utf8") : "";
    if (current !== html) {
      console.error(`index.html is out of date. Run: npm run build  (expected sha ${sha})`);
      process.exit(1);
    }
    console.log(`index.html is up to date (${html.length} bytes, sha ${sha})`);
  } else {
    writeFileSync(out, html);
    console.log(`built ${out} (${html.length} bytes, sha ${sha})`);
  }
}
