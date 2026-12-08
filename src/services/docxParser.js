// Client-Side DOCX Text Extractor using Mammoth.js

import mammoth from 'mammoth';

export async function parseDocxFile(file) {
  try {
    const arrayBuffer = await file.arrayBuffer();
    const result = await mammoth.extractRawText({ arrayBuffer });
    return result.value || "";
  } catch (err) {
    console.error("DOCX Parsing error:", err);
    return await file.text();
  }
}
