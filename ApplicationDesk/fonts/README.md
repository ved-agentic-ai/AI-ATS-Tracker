# Fonts for PDF export

`LiberationSans-Regular.ttf`, `-Bold.ttf` and `-Italic.ttf` are the unmodified Liberation Sans 2.1.5 files (SIL Open Font License 1.1, see `OFL.txt`).

The PDF design uses the standard Helvetica font, which only covers Western European letters. When a CV or letter contains any other character (Polish ł, Czech ř, Greek, Cyrillic, …), the app loads these files and embeds Liberation Sans in that PDF instead, so every character prints exactly. Liberation Sans has the same character widths as Helvetica/Arial, so line breaks and page breaks stay the same. PDFs with only Western European text are unchanged (no font embedded).

The files are loaded only when needed, from `fonts/` next to `index.html` (Claude artifact, Vercel) or from `/fonts/` on the Java service.
