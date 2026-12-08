// Client-Side PDF Text Extractor using pdfjs-dist with safe dynamic loading

export async function parsePdfFile(file) {
  try {
    const pdfjsLib = await import('pdfjs-dist');
    
    if (pdfjsLib?.GlobalWorkerOptions) {
      pdfjsLib.GlobalWorkerOptions.workerSrc = `https://cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjsLib.version || '3.11.174'}/pdf.worker.min.js`;
    }

    const arrayBuffer = await file.arrayBuffer();
    const typedArray = new Uint8Array(arrayBuffer);
    const pdf = await pdfjsLib.getDocument({ data: typedArray }).promise;
    let extractedText = "";

    for (let i = 1; i <= pdf.numPages; i++) {
      const page = await pdf.getPage(i);
      const content = await page.getTextContent();
      const pageStrings = content.items.map(item => item.str);
      extractedText += pageStrings.join(" ") + "\n";
    }

    return extractedText;
  } catch (err) {
    console.error("PDF Parsing error:", err);
    return await file.text();
  }
}
