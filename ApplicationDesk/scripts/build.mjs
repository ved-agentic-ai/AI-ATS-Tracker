#!/usr/bin/env node
// Builds the single-file app (index.html) from src/ using build.manifest.json.
// No dependencies: the output must run as one self-contained HTML file, both as a
// Claude artifact and on any static host (Vercel, Netlify, GitHub Pages, a USB stick).
//
//   node scripts/build.mjs            -> writes index.html
//   node scripts/build.mjs --check    -> fails if index.html is out of date (used in CI)
//   node scripts/build.mjs --out x.html
import { readFileSync, writeFileSync, existsSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { createHash } from "node:crypto";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const read = p => readFileSync(join(root, p), "utf8");

export function build() {
  const m = JSON.parse(read("build.manifest.json"));
  let html = read(m.documentStart);
  html += '<style data-app="1">' + m.styles.map(read).join("") + "</style>";
  html += read(m.documentEnd);
  html += m.bundles.map(b => '<script data-app="1">\n' + b.files.map(read).join("") + "</script>").join("\n");
  html += read(m.bodyEnd);
  for (const [key, file] of Object.entries(m.generated || {})) html = html.replace(key, () => read(file));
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
