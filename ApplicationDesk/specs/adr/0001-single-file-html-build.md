# ADR-0001: Single self-contained HTML file, built from layered sources

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

The app must run as a Claude artifact (one HTML document, strict CSP, no server) and also on any static host or from disk. A framework build (React + Vite) would need a bundling step and produces several files.

## Decision

Write the app in plain JavaScript with no runtime framework. Keep sources in `src/` by layer and concatenate them with a dependency-free script (`scripts/build.mjs`) in the order given by `build.manifest.json`. Load heavy libraries (jsPDF, pdf.js, docx, JSZip, mammoth) from jsDelivr only when needed.

## Consequences

- + One file to publish, copy, email or self-host; works offline except AI and lazy libraries.
- + No toolchain to break; the build is ~80 lines and reproducible.
- − Files share one scope, so load order matters and dependencies are implicit (see ARCHITECTURE §9, Dependency inversion).
- − No tree-shaking or type checking yet.

## Later

Move to native ES modules bundled by esbuild into one file, with JSDoc types and `// @ts-check`, once the CI pipeline is in place. The manifest order then becomes explicit imports.
